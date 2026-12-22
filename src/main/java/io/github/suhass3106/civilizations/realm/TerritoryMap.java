package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TerritoryRegion;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;

final class TerritoryMap {
	static final int CHUNKS = 128;

	private static final int MAX_HOLDERS = 250;
	private static final byte NO_HOLDER = 1;

	record Snapshot(ViewPart.TerritoryPart part, Set<Integer> kingdomIds) {
	}

	private record Inputs(TerritoryRegion region, int filled, Map<String, Optional<Territory.Holder>> holders) {
	}

	private record Grid(byte[] holderIndex, List<ViewPart.HolderRow> holders, List<ViewPart.PlaceRow> resources) {
	}

	private TerritoryRegion region;
	private Set<String> neighbours = Set.of();
	private Inputs inputs;
	private Grid grid;

	static void prepare(CivServer civ, ServerLevel overworld, PlayerRef player, Village village) {
		civ.territory().region(civ, overworld, areaAround(village));
		civ.territory().neighbours(civ, overworld, KingdomKnowledge.ownedDistricts(civ.state(), player));
	}

	Snapshot update(CivServer civ, ServerLevel overworld, PlayerRef player, Village village) {
		TerritoryService service = civ.territory();
		Area area = areaAround(village);
		if (region == null || !region.area().equals(area)) {
			region = service.region(civ, overworld, area);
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
		Inputs next = new Inputs(region, region.filled(), holders);
		if (!next.equals(inputs)) {
			grid = grid(region, holders);
			inputs = next;
		}
		List<ViewPart.PlaceRow> places = new ArrayList<>(settlements(civ.state(), area, known));
		places.addAll(grid.resources());
		return new Snapshot(new ViewPart.TerritoryPart(area.minChunkX(), area.minChunkZ(), CHUNKS,
			grid.holderIndex(), grid.holders(), places),
			KingdomKnowledge.knownKingdomIds(civ.state(), player, holders.values()));
	}

	private static Area areaAround(Village village) {
		return new Area((village.centre.x() >> 4) - CHUNKS / 2, (village.centre.z() >> 4) - CHUNKS / 2, CHUNKS);
	}

	private static Grid grid(TerritoryRegion region, Map<String, Optional<Territory.Holder>> knownHolders) {
		byte[] holderIndex = new byte[CHUNKS * CHUNKS];
		List<ViewPart.HolderRow> holders = new ArrayList<>();
		Map<String, Integer> slots = new HashMap<>();
		Map<String, long[]> resourceTotals = new HashMap<>();
		Map<String, Resource> resourceTypes = new HashMap<>();
		for (int row = 0; row < CHUNKS; row++) {
			for (int column = 0; column < CHUNKS; column++) {
				if (!region.isFilled(column, row)) {
					continue;
				}
				int index = row * CHUNKS + column;
				Optional<Territory.District> found = region.at(column, row);
				if (found.isEmpty()) {
					holderIndex[index] = NO_HOLDER;
					continue;
				}
				Territory.District district = found.get();
				Optional<Territory.Holder> holder = knownHolders.get(district.key());
				if (holder == null) {
					continue;
				}
				if (holder.isEmpty()) {
					holderIndex[index] = NO_HOLDER;
					continue;
				}
				holderIndex[index] = (byte) slotOf(holder.get(), slots, holders);
				if (district.resource() != null) {
					long[] total = resourceTotals.computeIfAbsent(district.key(), ignored -> new long[3]);
					total[0] += ((region.area().minChunkX() + column) << 4) + 8;
					total[1] += ((region.area().minChunkZ() + row) << 4) + 8;
					total[2] += 1;
					resourceTypes.putIfAbsent(district.key(), district.resource());
				}
			}
		}
		return new Grid(holderIndex, holders, resources(resourceTotals, resourceTypes));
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

	private static List<ViewPart.PlaceRow> resources(Map<String, long[]> totals, Map<String, Resource> types) {
		List<ViewPart.PlaceRow> places = new ArrayList<>();
		totals.forEach((key, total) -> places.add(new ViewPart.PlaceRow("", (int) (total[0] / total[2]),
			(int) (total[1] / total[2]), types.get(key).name().toLowerCase(Locale.ROOT))));
		return places;
	}

	private static List<ViewPart.PlaceRow> settlements(CivWorldState state, Area area, Set<String> known) {
		int minX = area.minChunkX() << 4;
		int minZ = area.minChunkZ() << 4;
		int maxX = minX + (CHUNKS << 4);
		int maxZ = minZ + (CHUNKS << 4);
		List<ViewPart.PlaceRow> places = new ArrayList<>();
		for (Village v : state.villages) {
			if (v.siteKey != null && !known.contains(v.siteKey)) {
				continue;
			}
			int x = v.centre.x();
			int z = v.centre.z();
			if (x < minX || x >= maxX || z < minZ || z >= maxZ) {
				continue;
			}
			Optional<Kingdom> kingdom = Kingdoms.of(state, v.id);
			boolean capital = kingdom.filter(k -> k.capitalId == v.id).isPresent();
			places.add(new ViewPart.PlaceRow(v.name, x, z, capital ? "capital" : "settlement"));
			if (capital && kingdom.get().name != null && !kingdom.get().name.isEmpty()) {
				places.add(new ViewPart.PlaceRow(kingdom.get().name, x, z, "kingdom"));
			}
		}
		return places;
	}
}
