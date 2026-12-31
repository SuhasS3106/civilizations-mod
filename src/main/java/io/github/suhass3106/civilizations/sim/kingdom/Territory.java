package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.Reach;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.Reaches;
import io.github.suhass3106.civilizations.sim.world.RecentMap;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class Territory {
	private static final int MAX_TILES = 1024;

	public record District(String key, Resource resource) {
	}

	public record Holder(String siteCell, Integer kingdomId, String name, int colour) {
		public Realm realm() {
			return kingdomId != null ? Realm.of(kingdomId) : Realm.ofCell(siteCell);
		}
	}

	private final WorldPlanView plan;
	private final CivWorldState state;
	private final Reaches reaches;
	private final LandMap land;
	private final RecentMap<TileKey, LandTile> tiles = new RecentMap<>(MAX_TILES);
	private final Map<String, Optional<District>> landBelowDeposits = new ConcurrentHashMap<>();
	private final Map<String, Optional<String>> seatsOfLands = new ConcurrentHashMap<>();

	public Territory(WorldPlanView plan, CivWorldState state) {
		this(plan, state, Reach.DEFAULT_MAX_COST);
	}

	public Territory(WorldPlanView plan, CivWorldState state, int maxCost) {
		this(plan, state, new Reaches(plan.sampler(), maxCost), Seats.of(state));
	}

	private Territory(WorldPlanView plan, CivWorldState state, Reaches reaches, Seats seats) {
		this.plan = plan;
		this.state = state;
		this.reaches = reaches;
		this.land = new LandMap(plan, reaches, seats);
	}

	Territory with(Seats seats) {
		return new Territory(plan, state, reaches, seats);
	}

	void keepTiles(Territory earlier, Set<TileKey> changed) {
		earlier.tiles.copy().forEach((key, tile) -> {
			if (!changed.contains(key)) {
				tiles.get(key, unchanged -> tile);
			}
		});
	}

	Set<TileKey> tilesNear(Collection<String> districtKeys) {
		Set<TileKey> near = new HashSet<>();
		for (String key : districtKeys) {
			if (DistrictKey.isResource(key)) {
				districtChunks(key).forEach(chunk -> near.addAll(TileKey.near(ChunkKey.unpack(chunk), 1)));
			} else if (!DistrictKey.isDeposit(key)) {
				place(key).ifPresent(place -> near.addAll(TileKey.near(
					ChunkKey.ofBlock(place.pad().centreX(), place.pad().centreZ()), reaches.radius() + LandMap.GAP)));
			}
		}
		return near;
	}

	Relations.Borders borders() {
		Set<TileKey> near = tilesNear(seats().keysOfKingdoms(plan));
		Set<TileKey> all = new HashSet<>(near);
		near.parallelStream().map(this::tile).flatMap(LandTile::homesOfLands).toList().forEach(all::add);
		Map<Long, Integer> common = new HashMap<>();
		Map<Long, Integer> contested = new HashMap<>();
		all.parallelStream().map(this::tile).toList().forEach(tile -> {
			tile.commonChunks().forEach((pair, count) -> common.merge(pair, count, Integer::sum));
			tile.contestedLands().forEach((pair, count) -> contested.merge(pair, count, Integer::sum));
		});
		return new Relations.Borders(Map.copyOf(common), Map.copyOf(contested));
	}

	public WorldPlanView plan() {
		return plan;
	}

	public Seats seats() {
		return land.seats();
	}

	public boolean isReady(TileKey key) {
		return tiles.known(key).isPresent();
	}

	public LandTile tile(TileKey key) {
		return tiles.get(key, land::tile);
	}

	public Set<String> neighboursOf(Collection<String> ownedDistrictKeys) {
		Set<String> neighbours = new HashSet<>();
		Set<Long> boundaryChunks = new HashSet<>();
		for (String key : ownedDistrictKeys) {
			for (long packed : districtChunks(key)) {
				ChunkKey.unpack(packed).sides().forEach(side -> boundaryChunks.add(side.packed()));
			}
		}
		for (long packed : boundaryChunks) {
			ChunkKey chunk = ChunkKey.unpack(packed);
			at(chunk.x(), chunk.z()).map(District::key).ifPresent(other -> {
				if (!ownedDistrictKeys.contains(other)) {
					neighbours.add(other);
				}
			});
		}
		return neighbours;
	}

	private Collection<Long> districtChunks(String key) {
		if (DistrictKey.isResource(key)) {
			return plan.lands().byKey(key).map(ResourceLand::chunks).orElse(Set.of());
		}
		if (DistrictKey.isDeposit(key)) {
			return plan.deposits().byKey(key).map(DepositLand::chunks).orElse(Set.of());
		}
		return place(key).map(place -> reaches.of(place).keySet()).orElse(Set.of());
	}

	private Optional<ReachSite> place(String seatKey) {
		if (DistrictKey.isPlanted(seatKey)) {
			return seats().planted().stream()
				.filter(seat -> seat.key().equals(seatKey))
				.map(Seat::place)
				.findFirst();
		}
		SiteKey siteKey = SiteKey.parse(seatKey);
		return plan.sites().inCell(siteKey.cellX(), siteKey.cellZ()).stream()
			.filter(site -> site.key().equals(siteKey))
			.map(ReachSite::of)
			.findFirst();
	}

	public Optional<District> at(int chunkX, int chunkZ) {
		return tile(TileKey.of(chunkX, chunkZ)).district(new ChunkKey(chunkX, chunkZ));
	}

	public Optional<Holder> holder(String districtKey) {
		if (DistrictKey.isClaimable(districtKey)) {
			Integer claimedKingdomId = state.claimedLands.get(districtKey);
			if (claimedKingdomId != null) {
				return Kingdoms.byId(state, claimedKingdomId).map(Territory::activeHolder);
			}
			return DistrictKey.isDeposit(districtKey)
				? below(districtKey).flatMap(district -> holder(district.key()))
				: seatOfLand(districtKey).filter(seat -> !seat.equals(districtKey)).flatMap(this::holder);
		}
		for (Village village : state.villages) {
			if (village.landKey().filter(districtKey::equals).isPresent()) {
				Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
				if (kingdom.isPresent()) {
					return Optional.of(activeHolder(kingdom.get()));
				}
			}
		}
		if (DistrictKey.isPlanted(districtKey)) {
			return Optional.empty();
		}
		return Optional.of(cellHolder(Founding.cellText(SiteKey.parse(districtKey))));
	}

	private Optional<District> below(String depositKey) {
		return landBelowDeposits.computeIfAbsent(depositKey, key ->
			plan.deposits().byKey(key).flatMap(deposit -> at(deposit.chunkX(), deposit.chunkZ())));
	}

	private Optional<String> seatOfLand(String resourceKey) {
		return seatsOfLands.computeIfAbsent(resourceKey, key -> plan.lands().byKey(key)
			.flatMap(resourceLand -> Optional.ofNullable(tile(TileKey.of(resourceLand)).seatByLand().get(key))));
	}

	public void prepareHolder(String districtKey) {
		if (DistrictKey.isDeposit(districtKey)) {
			below(districtKey).ifPresent(district -> prepareHolder(district.key()));
		} else if (DistrictKey.isResource(districtKey)) {
			seatOfLand(districtKey).filter(seat -> !seat.equals(districtKey)).ifPresent(this::prepareHolder);
		} else if (!DistrictKey.isPlanted(districtKey)) {
			capitalOf(Founding.cellText(SiteKey.parse(districtKey)));
		}
	}

	private Optional<SettlementSite> capitalOf(String siteCell) {
		SiteKey capital = Founding.capitalKey(siteCell);
		return plan.sites().inCell(capital.cellX(), capital.cellZ()).stream()
			.filter(SettlementSite::capital)
			.findFirst();
	}

	public Optional<Holder> holderAt(int chunkX, int chunkZ) {
		return at(chunkX, chunkZ).flatMap(district -> holder(district.key()));
	}

	private Holder cellHolder(String siteCell) {
		SiteKey capitalKey = Founding.capitalKey(siteCell);
		Optional<Kingdom> active = Founding.founded(state, capitalKey);
		if (active.isPresent()) {
			return activeHolder(active.get());
		}
		int colour = KingdomNames.colour(capitalKey.cellX(), capitalKey.cellZ());
		String name = capitalOf(siteCell)
			.map(capital -> KingdomNames.kingdom(state, capital.seed()))
			.orElse("");
		return new Holder(siteCell, null, name, colour);
	}

	private static Holder activeHolder(Kingdom kingdom) {
		return new Holder(kingdom.siteCell, kingdom.id, kingdom.name, kingdom.colour);
	}
}
