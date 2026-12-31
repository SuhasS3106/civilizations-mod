package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.Reaches;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;

public final class LandMap {
	public static final int TILE = 32;
	public static final int GAP = 8;

	private static final int LANDS_AROUND = 2 * TILE;
	private static final int SITES_AROUND = 2 * TILE * 16;

	public record TileKey(int x, int z) {
		public static TileKey of(int chunkX, int chunkZ) {
			return new TileKey(Math.floorDiv(chunkX, TILE), Math.floorDiv(chunkZ, TILE));
		}

		public static TileKey of(ResourceLand land) {
			ChunkKey first = ChunkKey.unpack(land.firstChunk());
			return of(first.x(), first.z());
		}

		public static Set<TileKey> near(ChunkKey chunk, int distance) {
			TileKey first = of(chunk.x() - distance, chunk.z() - distance);
			TileKey last = of(chunk.x() + distance, chunk.z() + distance);
			Set<TileKey> near = new HashSet<>();
			for (int tileX = first.x; tileX <= last.x; tileX++) {
				for (int tileZ = first.z; tileZ <= last.z; tileZ++) {
					near.add(new TileKey(tileX, tileZ));
				}
			}
			return near;
		}

		Set<TileKey> around() {
			return near(centre(), TILE);
		}

		ChunkKey centre() {
			return new ChunkKey(x * TILE + TILE / 2, z * TILE + TILE / 2);
		}

		List<ChunkKey> chunks() {
			List<ChunkKey> chunks = new ArrayList<>(TILE * TILE);
			for (int dx = 0; dx < TILE; dx++) {
				for (int dz = 0; dz < TILE; dz++) {
					chunks.add(new ChunkKey(x * TILE + dx, z * TILE + dz));
				}
			}
			return chunks;
		}
	}

	private final WorldPlanView plan;
	private final Reaches reaches;
	private final Seats seats;

	public LandMap(WorldPlanView plan, Reaches reaches, Seats seats) {
		this.plan = plan;
		this.reaches = reaches;
		this.seats = seats;
	}

	public WorldPlanView plan() {
		return plan;
	}

	public Seats seats() {
		return seats;
	}

	public LandTile tile(TileKey key) {
		prepare(key.centre());
		LandSpread spread = new LandSpread(plan, reaches, seats);
		LandGroups groups = new LandGroups(spread, seats);
		Map<Long, String> seatByChunk = owners(key.chunks(), groups);
		Map<String, String> seatByLand = new HashMap<>();
		Map<Long, Integer> contested = new HashMap<>();
		Map<Long, ResourceLand> landByChunk = new HashMap<>();
		key.chunks().forEach(chunk ->
			spread.land(chunk).ifPresent(land -> landByChunk.put(chunk.packed(), land)));
		landByChunk.values().stream()
			.distinct()
			.filter(land -> TileKey.of(land).equals(key))
			.forEach(land -> {
				groups.seat(ChunkKey.unpack(land.firstChunk())).ifPresent(seat -> seatByLand.put(land.key(), seat));
				if (!seats.claims().containsKey(land.key())) {
					countRivals(spread.border(land), contested);
				}
			});
		return new LandTile(key, Map.copyOf(seatByChunk), Map.copyOf(landByChunk), Map.copyOf(seatByLand),
			Map.copyOf(commonChunks(key, groups)), Map.copyOf(contested));
	}

	private void prepare(ChunkKey centre) {
		int x = centre.x() * 16;
		int z = centre.z() * 16;
		plan.sites().prepareNear(x, z, SITES_AROUND, ForkJoinPool.commonPool());
		plan.sites().near(x, z, SITES_AROUND).parallelStream().map(ReachSite::of).forEach(reaches::of);
		plan.lands().prepareNear(centre.x(), centre.z(), LANDS_AROUND);
	}

	Map<Long, String> owners(Collection<ChunkKey> chunks) {
		return owners(chunks, new LandGroups(new LandSpread(plan, reaches, seats), seats));
	}

	private static Map<Long, String> owners(Collection<ChunkKey> chunks, LandGroups groups) {
		Map<Long, String> owners = new HashMap<>();
		chunks.forEach(chunk -> groups.seat(chunk).ifPresent(seat -> owners.put(chunk.packed(), seat)));
		return owners;
	}

	private void countRivals(Map<String, Integer> border, Map<Long, Integer> contested) {
		List<Integer> rivals = border.keySet().stream()
			.map(seat -> seats.realmOf(seat).kingdomId())
			.filter(Objects::nonNull)
			.distinct()
			.toList();
		for (int first = 0; first < rivals.size(); first++) {
			for (int second = first + 1; second < rivals.size(); second++) {
				contested.merge(Relations.key(rivals.get(first), rivals.get(second)), 1, Integer::sum);
			}
		}
	}

	private Map<Long, Integer> commonChunks(TileKey key, LandGroups groups) {
		Map<Long, Integer> common = new HashMap<>();
		for (ChunkKey chunk : key.chunks()) {
			Integer owner = kingdomAt(chunk, groups);
			if (owner == null) {
				continue;
			}
			for (ChunkKey side : List.of(chunk.moved(1, 0), chunk.moved(0, 1))) {
				Integer other = kingdomAt(side, groups);
				if (other != null && !other.equals(owner)) {
					common.merge(Relations.key(owner, other), 1, Integer::sum);
				}
			}
		}
		return common;
	}

	private Integer kingdomAt(ChunkKey chunk, LandGroups groups) {
		return groups.seat(chunk).map(seat -> seats.realmOf(seat).kingdomId()).orElse(null);
	}
}
