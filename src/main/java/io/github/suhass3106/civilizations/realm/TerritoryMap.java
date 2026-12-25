package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews.KnownLand;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TerritoryRegion;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;

final class TerritoryMap {
	private static final int CHUNKS = MapWindow.CHUNKS;
	private static final int MAX_HOLDERS = 250;
	private static final byte NO_HOLDER = 1;

	record Snapshot(ViewPart.TerritoryPart part, Set<Integer> kingdomIds, ViewPart.SightPart sight,
			List<KnownLand> lands) {
	}

	private record Inputs(TerritoryRegion region, int filled, Map<String, Optional<Territory.Holder>> holders,
			ViewPart.SightPart sight) {
	}

	private record Grid(byte[] holderIndex, List<ViewPart.HolderRow> holders, List<KnownLand> lands) {
	}

	private static final class LandTotal {
		private final Territory.District district;
		private final Optional<Territory.Holder> holder;
		private long x;
		private long z;
		private int chunks;

		private LandTotal(Territory.District district, Optional<Territory.Holder> holder) {
			this.district = district;
			this.holder = holder;
		}

		private void add(int chunkX, int chunkZ) {
			x += (chunkX << 4) + 8;
			z += (chunkZ << 4) + 8;
			chunks++;
		}

		private KnownLand land() {
			return new KnownLand(district, holder, (int) (x / chunks), (int) (z / chunks));
		}
	}

	private TerritoryRegion region;
	private Set<String> neighbours = Set.of();
	private final MapSight mapSight = new MapSight();
	private Inputs inputs;
	private Grid grid;

	static void prepare(CivServer civ, ServerLevel overworld, PlayerRef player, MapWindow window) {
		civ.territory().region(civ, overworld, area(window));
		civ.territory().neighbours(civ, overworld, KingdomKnowledge.ownedDistricts(civ.state(), player));
	}

	Snapshot update(CivServer civ, ServerLevel overworld, PlayerRef player, MapWindow window) {
		TerritoryService service = civ.territory();
		Area wanted = area(window);
		if (region == null || (region.complete() && !region.area().equals(wanted))) {
			TerritoryRegion next = service.region(civ, overworld, wanted);
			if (region != null) {
				next.fillFrom(region);
			}
			region = next;
		}
		Set<String> owned = KingdomKnowledge.ownedDistricts(civ.state(), player);
		neighbours = service.neighbours(civ, overworld, owned).orElse(neighbours);
		Set<String> known = KingdomKnowledge.knownDistricts(civ.state(), player, owned, neighbours);
		Map<String, Optional<Territory.Holder>> holders = new HashMap<>();
		for (String district : known) {
			if (service.holderReady(civ, overworld, district)) {
				holders.put(district, service.holder(civ, overworld, district));
			}
		}
		ViewPart.SightPart sight = mapSight.update(civ.state(), player, owned, region, window);
		Area area = region.area();
		List<Deposit> seen = civ.deposits().in(civ, overworld, area).stream()
			.filter(deposit -> sight.sees(deposit.chunkX(), deposit.chunkZ()))
			.filter(deposit -> service.holderReady(civ, overworld, deposit.key())).toList();
		Map<Long, Territory.District> claimed = new HashMap<>();
		for (Deposit deposit : seen) {
			if (civ.state().claimedLands.containsKey(deposit.key())) {
				holders.put(deposit.key(), service.holder(civ, overworld, deposit.key()));
				DepositLand.chunks(deposit).forEach(chunk -> claimed.put(chunk, DepositLand.district(deposit)));
			}
		}
		Inputs current = new Inputs(region, region.filled(), holders, sight);
		if (!current.equals(inputs)) {
			grid = grid(region, holders, claimed, sight);
			inputs = current;
		}
		Set<Kind> kinds = LandSurvey.visibleDeposits(civ, player);
		List<Deposit> visible = seen.stream().filter(deposit -> kinds.contains(deposit.kind())).toList();
		return new Snapshot(new ViewPart.TerritoryPart(area.minChunkX(), area.minChunkZ(), CHUNKS,
			grid.holderIndex(), grid.holders(), places(grid.lands(), visible)),
			KingdomKnowledge.knownKingdomIds(civ.state(), player, holders.values()), sight,
			Stream.concat(grid.lands().stream(), visible.stream().map(deposit ->
				new KnownLand(DepositLand.district(deposit), service.holder(civ, overworld, deposit.key()),
					(deposit.chunkX() << 4) + 8, (deposit.chunkZ() << 4) + 8))).toList());
	}

	private static Area area(MapWindow window) {
		return new Area(window.minChunkX(), window.minChunkZ(), CHUNKS);
	}

	private static Grid grid(TerritoryRegion region, Map<String, Optional<Territory.Holder>> knownHolders,
			Map<Long, Territory.District> claimedDeposits, ViewPart.SightPart sight) {
		byte[] holderIndex = new byte[CHUNKS * CHUNKS];
		List<ViewPart.HolderRow> holders = new ArrayList<>();
		Map<String, Integer> slots = new HashMap<>();
		Map<String, LandTotal> lands = new LinkedHashMap<>();
		for (int row = 0; row < CHUNKS; row++) {
			for (int column = 0; column < CHUNKS; column++) {
				if (!region.isFilled(column, row)
					|| !sight.sees(region.area().minChunkX() + column, region.area().minChunkZ() + row)) {
					continue;
				}
				int index = row * CHUNKS + column;
				long chunk = new ChunkKey(region.area().minChunkX() + column, region.area().minChunkZ() + row).packed();
				Optional<Territory.District> found = claimedDeposits.containsKey(chunk)
					? Optional.of(claimedDeposits.get(chunk)) : region.at(column, row);
				if (found.isEmpty()) {
					holderIndex[index] = NO_HOLDER;
					continue;
				}
				Territory.District district = found.get();
				Optional<Territory.Holder> holder = knownHolders.get(district.key());
				if (holder == null) {
					continue;
				}
				holderIndex[index] = holder.map(h -> (byte) slotOf(h, slots, holders)).orElse(NO_HOLDER);
				if (DistrictKey.isResource(district.key())) {
					lands.computeIfAbsent(district.key(), ignored -> new LandTotal(district, holder))
						.add(region.area().minChunkX() + column, region.area().minChunkZ() + row);
				}
			}
		}
		return new Grid(holderIndex, holders, lands.values().stream().map(LandTotal::land).toList());
	}

	private static int slotOf(Territory.Holder holder, Map<String, Integer> slots, List<ViewPart.HolderRow> holders) {
		String key = holder.kingdomId() != null ? "k:" + holder.kingdomId() : "c:" + holder.siteCell();
		return slots.computeIfAbsent(key, ignored -> {
			if (holders.size() >= MAX_HOLDERS) {
				return (int) NO_HOLDER;
			}
			holders.add(new ViewPart.HolderRow(Optional.ofNullable(holder.kingdomId()), holder.name(),
				holder.colour()));
			return holders.size() + 1;
		});
	}

	private static List<ViewPart.PlaceRow> places(List<KnownLand> lands, List<Deposit> deposits) {
		return Stream.concat(
			lands.stream().map(land -> new ViewPart.PlaceRow("", land.x(), land.z(),
				land.district().resource().name().toLowerCase(Locale.ROOT))),
			deposits.stream().map(deposit -> new ViewPart.PlaceRow("", (deposit.chunkX() << 4) + 8,
				(deposit.chunkZ() << 4) + 8, deposit.kind().name().toLowerCase(Locale.ROOT)))).toList();
	}
}
