package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.Collectors;

public final class Reach {
	public static final int DEFAULT_MAX_COST = 260;
	public static final int STEP_COST = 10;
	public static final int BIOME_CHANGE_COST = 15;
	public static final int RIVER_COST = 120;

	private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
	private static final Comparator<SiteKey> SITE_ORDER = Comparator
		.comparingInt(SiteKey::cellX)
		.thenComparingInt(SiteKey::cellZ)
		.thenComparingInt(SiteKey::index);

	public record ReachSite(String key, GroundPad pad) {
		public ReachSite(String key, int x, int z) {
			this(key, new GroundPad(x, z, 0, 0, 0));
		}

		public static ReachSite of(SettlementSite site) {
			return new ReachSite(site.key().text(), site.pad());
		}
	}

	private record Node(long packed, int cx, int cz, int cost, String biome) {
	}

	private Reach() {
	}

	public static Map<Long, Integer> from(ReachSite site, WorldSampler sampler, int maxCost) {
		ChunkKey start = ChunkKey.ofBlock(site.pad().centreX(), site.pad().centreZ());
		long startPacked = start.packed();
		Set<Long> built = site.pad().chunks().stream().map(ChunkKey::packed).collect(Collectors.toSet());
		Map<Long, Land> lands = new HashMap<>();
		Map<Long, String> biomes = new HashMap<>();
		String startBiome = biomeAt(start.x(), start.z(), startPacked, sampler, biomes);
		Map<Long, Integer> costs = new HashMap<>();
		costs.put(startPacked, 0);
		PriorityQueue<Node> queue = new PriorityQueue<>(
			Comparator.comparingInt(Node::cost).thenComparingLong(Node::packed));
		queue.add(new Node(startPacked, start.x(), start.z(), 0, startBiome));
		while (!queue.isEmpty()) {
			Node current = queue.poll();
			if (current.cost() > costs.getOrDefault(current.packed(), Integer.MAX_VALUE)) {
				continue;
			}
			for (int[] dir : DIRS) {
				int nx = current.cx() + dir[0];
				int nz = current.cz() + dir[1];
				long nextPacked = new ChunkKey(nx, nz).packed();
				boolean onBuiltGround = built.contains(nextPacked);
				Land nextLand = onBuiltGround ? Land.FARMLAND : landAt(nx, nz, nextPacked, sampler, lands);
				if (nextLand == Land.OCEAN) {
					continue;
				}
				String nextBiome = biomeAt(nx, nz, nextPacked, sampler, biomes);
				int step = STEP_COST
					+ (onBuiltGround || current.biome().equals(nextBiome) ? 0 : BIOME_CHANGE_COST)
					+ (nextLand == Land.RIVER ? RIVER_COST : 0);
				int nextCost = current.cost() + step;
				if (nextCost <= maxCost && nextCost < costs.getOrDefault(nextPacked, Integer.MAX_VALUE)) {
					costs.put(nextPacked, nextCost);
					queue.add(new Node(nextPacked, nx, nz, nextCost, nextBiome));
				}
			}
		}
		return Map.copyOf(costs);
	}

	public static Optional<String> owner(long chunk, Map<String, Map<Long, Integer>> reaches) {
		String bestKey = null;
		int bestCost = Integer.MAX_VALUE;
		for (Map.Entry<String, Map<Long, Integer>> entry : reaches.entrySet()) {
			Integer cost = entry.getValue().get(chunk);
			if (cost == null) {
				continue;
			}
			String key = entry.getKey();
			if (cost < bestCost || (cost == bestCost && (bestKey == null || compareAge(key, bestKey) < 0))) {
				bestCost = cost;
				bestKey = key;
			}
		}
		return Optional.ofNullable(bestKey);
	}

	private static int compareAge(String first, String second) {
		boolean planted = DistrictKey.isPlanted(first);
		if (planted != DistrictKey.isPlanted(second)) {
			return planted ? 1 : -1;
		}
		return planted
			? Integer.compare(DistrictKey.plantedVillage(first), DistrictKey.plantedVillage(second))
			: SITE_ORDER.compare(SiteKey.parse(first), SiteKey.parse(second));
	}

	private static Land landAt(int cx, int cz, long packed, WorldSampler sampler, Map<Long, Land> cache) {
		Land cached = cache.get(packed);
		if (cached != null) {
			return cached;
		}
		Land land = sampler.land((cx << 4) + 8, (cz << 4) + 8);
		cache.put(packed, land);
		return land;
	}

	private static String biomeAt(int cx, int cz, long packed, WorldSampler sampler, Map<Long, String> cache) {
		String cached = cache.get(packed);
		if (cached != null) {
			return cached;
		}
		String biome = sampler.biome((cx << 4) + 8, (cz << 4) + 8);
		cache.put(packed, biome);
		return biome;
	}
}
