package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.Reach;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.Reaches;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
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
	private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	public record District(String key, Resource resource) {
	}

	public record Holder(String siteCell, Integer kingdomId, String name, int colour) {
		public Realm realm() {
			return kingdomId != null ? Realm.of(kingdomId) : Realm.ofCell(siteCell);
		}
	}

	private final WorldPlanView plan;
	private final CivWorldState state;
	private final int siteSearchRadius;
	private final Reaches reaches;
	private final Map<String, Optional<District>> landBelowDeposits = new ConcurrentHashMap<>();

	public Territory(WorldPlanView plan, CivWorldState state) {
		this(plan, state, Reach.DEFAULT_MAX_COST);
	}

	public Territory(WorldPlanView plan, CivWorldState state, int maxCost) {
		this.plan = plan;
		this.state = state;
		this.siteSearchRadius = (maxCost / Reach.STEP_COST + 2) * 16;
		this.reaches = new Reaches(plan.sampler(), maxCost);
	}

	public WorldPlanView plan() {
		return plan;
	}

	public Set<String> neighboursOf(Collection<String> ownedDistrictKeys) {
		return neighboursOf(ownedDistrictKeys, Seats.of(state));
	}

	public Set<String> neighboursOf(Collection<String> ownedDistrictKeys, Seats seats) {
		Set<String> neighbours = new HashSet<>();
		Set<Long> boundaryChunks = new HashSet<>();
		for (String key : ownedDistrictKeys) {
			for (long packed : districtChunks(key, seats)) {
				ChunkKey chunk = ChunkKey.unpack(packed);
				for (int[] dir : DIRS) {
					boundaryChunks.add(new ChunkKey(chunk.x() + dir[0], chunk.z() + dir[1]).packed());
				}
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

	private Collection<Long> districtChunks(String key, Seats seats) {
		if (DistrictKey.isPlanted(key)) {
			return seats.planted().stream()
				.filter(seat -> seat.key().equals(key))
				.findFirst()
				.map(seat -> (Collection<Long>) reaches.of(new ReachSite(seat.key(), seat.pad())).keySet())
				.orElse(Set.of());
		}
		if (DistrictKey.isResource(key)) {
			return plan.lands().byKey(key).map(land -> (Collection<Long>) land.chunks()).orElse(Set.of());
		}
		if (DistrictKey.isDeposit(key)) {
			return plan.deposits().byKey(key).map(DepositLand::chunks).orElse(Set.of());
		}
		SiteKey siteKey = SiteKey.parse(key);
		return plan.sites().inCell(siteKey.cellX(), siteKey.cellZ()).stream()
			.filter(s -> s.key().equals(siteKey))
			.findFirst()
			.map(site -> (Collection<Long>) reachOf(site).keySet())
			.orElse(Set.of());
	}

	public Optional<District> at(int chunkX, int chunkZ) {
		Optional<District> resource = plan.lands().at(chunkX, chunkZ)
			.map(land -> new District(land.key(), land.resource()));
		if (resource.isPresent()) {
			return resource;
		}
		int blockX = (chunkX << 4) + 8;
		int blockZ = (chunkZ << 4) + 8;
		Map<String, Map<Long, Integer>> near = new HashMap<>();
		for (SettlementSite site : plan.sites().near(blockX, blockZ, siteSearchRadius)) {
			near.put(site.key().text(), reachOf(site));
		}
		return Reach.owner(new ChunkKey(chunkX, chunkZ).packed(), near)
			.map(key -> new District(key, null));
	}

	public Optional<Holder> holder(String districtKey) {
		if (DistrictKey.isClaimable(districtKey)) {
			Integer claimedKingdomId = state.claimedLands.get(districtKey);
			if (claimedKingdomId != null) {
				return Kingdoms.byId(state, claimedKingdomId).map(Territory::activeHolder);
			}
			return DistrictKey.isDeposit(districtKey)
				? below(districtKey).flatMap(land -> holder(land.key()))
				: plan.firstOwners().siteCell(districtKey).map(this::cellHolder);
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

	public void prepareHolder(String districtKey) {
		if (DistrictKey.isDeposit(districtKey)) {
			below(districtKey).ifPresent(land -> prepareHolder(land.key()));
		} else if (DistrictKey.isResource(districtKey)) {
			plan.firstOwners().siteCell(districtKey).ifPresent(this::capitalOf);
		} else if (!DistrictKey.isPlanted(districtKey)) {
			capitalOf(Founding.cellText(SiteKey.parse(districtKey)));
		}
	}

	private Optional<SettlementSite> capitalOf(String siteCell) {
		String[] parts = siteCell.split(":");
		return plan.sites().inCell(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])).stream()
			.filter(SettlementSite::capital)
			.findFirst();
	}

	public Optional<Holder> holderAt(int chunkX, int chunkZ) {
		return at(chunkX, chunkZ).flatMap(district -> holder(district.key()));
	}

	private Holder cellHolder(String siteCell) {
		String[] parts = siteCell.split(":");
		int cellX = Integer.parseInt(parts[0]);
		int cellZ = Integer.parseInt(parts[1]);
		Optional<Kingdom> active = Founding.founded(state, new SiteKey(cellX, cellZ, 0));
		if (active.isPresent()) {
			return activeHolder(active.get());
		}
		int colour = KingdomNames.colour(cellX, cellZ);
		String name = capitalOf(siteCell)
			.map(capital -> KingdomNames.kingdom(state, capital.seed()))
			.orElse("");
		return new Holder(siteCell, null, name, colour);
	}

	private static Holder activeHolder(Kingdom kingdom) {
		return new Holder(kingdom.siteCell, kingdom.id, kingdom.name, kingdom.colour);
	}

	private Map<Long, Integer> reachOf(SettlementSite site) {
		return reaches.of(ReachSite.of(site));
	}
}
