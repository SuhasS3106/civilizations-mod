package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.SplittableRandom;

public final class ResourceLands {
	public static final int TILE_CHUNKS = 32;
	public static final int MIN_CHUNKS = 64;

	private static final int CENTER_MARGIN = 6;
	private static final int REGION_MARGIN = 16;
	private static final int MAX_CACHED_TILES = 256;
	private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	public enum Resource {
		WOOD,
		RICH_WOOD,
		ORE,
		COAL,
		OIL;

		public static Optional<Resource> of(Land land) {
			return switch (land) {
				case FOREST -> Optional.of(WOOD);
				case JUNGLE -> Optional.of(RICH_WOOD);
				case ROCKY -> Optional.of(ORE);
				default -> Optional.empty();
			};
		}
	}

	public record ResourceLand(String key, Resource resource, Set<Long> chunks) {
	}

	private record Tile(int x, int z) {
	}

	private record TileCenter(int tileX, int tileZ, int chunkX, int chunkZ) {
	}

	private record TileData(List<ResourceLand> lands, Map<Long, ResourceLand> byChunk) {
	}

	private final long worldSeed;
	private final WorldSampler sampler;
	private final SettlementSites sites;
	private final Map<Tile, TileData> tileCache = Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Tile, TileData> eldest) {
			return size() > MAX_CACHED_TILES;
		}
	});
	private final Map<Tile, TileCenter> centerCache = Collections.synchronizedMap(new LinkedHashMap<>(256, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Tile, TileCenter> eldest) {
			return size() > MAX_CACHED_TILES * 4;
		}
	});

	public ResourceLands(long worldSeed, WorldSampler sampler, SettlementSites sites) {
		this.worldSeed = worldSeed;
		this.sampler = sampler;
		this.sites = sites;
	}

	public WorldSampler sampler() {
		return sampler;
	}

	public Optional<ResourceLand> at(int chunkX, int chunkZ) {
		Tile owner = ownerTile(chunkX, chunkZ);
		long packed = new ChunkKey(chunkX, chunkZ).packed();
		return Optional.ofNullable(tileData(owner).byChunk().get(packed));
	}

	public Optional<ResourceLand> byKey(String resourceKey) {
		return DistrictKey.parseResource(resourceKey).flatMap(id -> {
			List<ResourceLand> lands = tileData(new Tile(id.tileX(), id.tileZ())).lands();
			if (id.index() < 0 || id.index() >= lands.size()) {
				return Optional.empty();
			}
			return Optional.of(lands.get(id.index()));
		});
	}

	private TileData tileData(Tile tile) {
		TileData existing = tileCache.get(tile);
		if (existing != null) {
			return existing;
		}
		TileData computed = computeTile(tile);
		synchronized (tileCache) {
			TileData raced = tileCache.get(tile);
			if (raced != null) {
				return raced;
			}
			tileCache.put(tile, computed);
			return computed;
		}
	}

	private TileData computeTile(Tile tile) {
		int minCx = tile.x() * TILE_CHUNKS - REGION_MARGIN;
		int maxCx = tile.x() * TILE_CHUNKS + TILE_CHUNKS + REGION_MARGIN - 1;
		int minCz = tile.z() * TILE_CHUNKS - REGION_MARGIN;
		int maxCz = tile.z() * TILE_CHUNKS + TILE_CHUNKS + REGION_MARGIN - 1;
		TileCenter[] nearbyCenters = nearbyCenters(tile);
		Map<Long, Resource> region = new HashMap<>();
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				if (!owns(tile, cx, cz, nearbyCenters)) {
					continue;
				}
				long packed = new ChunkKey(cx, cz).packed();
				Resource.of(sampler.land((cx << 4) + 8, (cz << 4) + 8))
					.ifPresent(resource -> region.put(packed, resource));
			}
		}
		if (region.size() < MIN_CHUNKS) {
			return new TileData(List.of(), Map.of());
		}
		Set<Long> padBlocked = padChunks(tile);
		if (!padBlocked.isEmpty()) {
			region.keySet().removeAll(padBlocked);
			if (region.size() < MIN_CHUNKS) {
				return new TileData(List.of(), Map.of());
			}
		}
		record Component(Resource resource, Set<Long> chunks, long minChunk) {
		}
		List<Component> components = new ArrayList<>();
		Set<Long> visited = new HashSet<>();
		for (Map.Entry<Long, Resource> entry : region.entrySet()) {
			long start = entry.getKey();
			if (!visited.add(start)) {
				continue;
			}
			Resource resource = entry.getValue();
			Set<Long> component = new HashSet<>();
			Queue<Long> queue = new ArrayDeque<>();
			queue.add(start);
			long minChunk = start;
			while (!queue.isEmpty()) {
				long current = queue.poll();
				component.add(current);
				if (current < minChunk) {
					minChunk = current;
				}
				ChunkKey key = ChunkKey.unpack(current);
				for (int[] dir : DIRS) {
					long neighbor = new ChunkKey(key.x() + dir[0], key.z() + dir[1]).packed();
					if (region.get(neighbor) == resource && visited.add(neighbor)) {
						queue.add(neighbor);
					}
				}
			}
			if (component.size() >= MIN_CHUNKS) {
				components.add(new Component(resource, Set.copyOf(component), minChunk));
			}
		}
		components.sort(Comparator.comparingLong(Component::minChunk));
		List<ResourceLand> lands = new ArrayList<>(components.size());
		Map<Long, ResourceLand> byChunk = new HashMap<>();
		for (int i = 0; i < components.size(); i++) {
			Component c = components.get(i);
			ResourceLand land = new ResourceLand(DistrictKey.resource(tile.x(), tile.z(), i), c.resource(), c.chunks());
			lands.add(land);
			for (long chunk : c.chunks()) {
				byChunk.put(chunk, land);
			}
		}
		return new TileData(List.copyOf(lands), Map.copyOf(byChunk));
	}

	private Set<Long> padChunks(Tile tile) {
		int centerBlockX = tile.x() * TILE_CHUNKS * 16 + TILE_CHUNKS * 8;
		int centerBlockZ = tile.z() * TILE_CHUNKS * 16 + TILE_CHUNKS * 8;
		int radius = (TILE_CHUNKS / 2 + REGION_MARGIN) * 16 + SettlementPlanner.HALF_CAPITAL + 16;
		Set<Long> blocked = new HashSet<>();
		for (SettlementSite site : sites.near(centerBlockX, centerBlockZ, radius)) {
			GroundPad pad = site.pad();
			int minCx = Math.floorDiv(pad.centreX() - pad.halfX(), 16);
			int maxCx = Math.floorDiv(pad.centreX() + pad.halfX(), 16);
			int minCz = Math.floorDiv(pad.centreZ() - pad.halfZ(), 16);
			int maxCz = Math.floorDiv(pad.centreZ() + pad.halfZ(), 16);
			for (int cx = minCx; cx <= maxCx; cx++) {
				for (int cz = minCz; cz <= maxCz; cz++) {
					blocked.add(new ChunkKey(cx, cz).packed());
				}
			}
		}
		return blocked;
	}

	private TileCenter[] nearbyCenters(Tile tile) {
		TileCenter[] centers = new TileCenter[9];
		int idx = 0;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				centers[idx++] = tileCenter(new Tile(tile.x() + dx, tile.z() + dz));
			}
		}
		return centers;
	}

	private static boolean owns(Tile tile, int chunkX, int chunkZ, TileCenter[] centers) {
		int bestX = 0;
		int bestZ = 0;
		long bestDist = Long.MAX_VALUE;
		for (TileCenter center : centers) {
			long rx = (long) chunkX - center.chunkX();
			long rz = (long) chunkZ - center.chunkZ();
			long dist = rx * rx + rz * rz;
			if (dist < bestDist || (dist == bestDist && (center.tileX() < bestX
					|| (center.tileX() == bestX && center.tileZ() < bestZ)))) {
				bestDist = dist;
				bestX = center.tileX();
				bestZ = center.tileZ();
			}
		}
		return bestX == tile.x() && bestZ == tile.z();
	}

	private Tile ownerTile(int chunkX, int chunkZ) {
		int baseTx = Math.floorDiv(chunkX, TILE_CHUNKS);
		int baseTz = Math.floorDiv(chunkZ, TILE_CHUNKS);
		Tile best = null;
		long bestDist = Long.MAX_VALUE;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				Tile candidate = new Tile(baseTx + dx, baseTz + dz);
				TileCenter center = tileCenter(candidate);
				long rx = (long) chunkX - center.chunkX();
				long rz = (long) chunkZ - center.chunkZ();
				long dist = rx * rx + rz * rz;
				if (dist < bestDist || (dist == bestDist && best != null
						&& (candidate.x() < best.x() || (candidate.x() == best.x() && candidate.z() < best.z())))) {
					bestDist = dist;
					best = candidate;
				}
			}
		}
		return best;
	}

	private TileCenter tileCenter(Tile tile) {
		TileCenter cached = centerCache.get(tile);
		if (cached != null) {
			return cached;
		}
		SplittableRandom random = new SplittableRandom(tileSeed(tile));
		int span = TILE_CHUNKS - 2 * CENTER_MARGIN;
		int cx = tile.x() * TILE_CHUNKS + CENTER_MARGIN + random.nextInt(span);
		int cz = tile.z() * TILE_CHUNKS + CENTER_MARGIN + random.nextInt(span);
		TileCenter center = new TileCenter(tile.x(), tile.z(), cx, cz);
		centerCache.put(tile, center);
		return center;
	}

	private long tileSeed(Tile tile) {
		long mixed = new SplittableRandom(worldSeed).nextLong() + tile.x() * 0x9E3779B97F4A7C15L;
		return new SplittableRandom(mixed).nextLong() + tile.z() * 0xC2B2AE3D27D4EB4FL;
	}
}
