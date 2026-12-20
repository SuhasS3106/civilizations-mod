package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class FirstOwners {
	private static final int MAX_NPC_DISTANCE = 4000;
	private static final int MAX_REACH_CHUNKS = Reach.DEFAULT_MAX_COST / Reach.STEP_COST + 2;
	private static final int MAX_CACHED_REACHES = 512;
	private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	private record BorderWin(String cell, int length) {
	}

	private record WonLand(String key, int length) {
	}

	private final long worldSeed;
	private final SettlementSites sites;
	private final ResourceLands lands;
	private final boolean npcOwnsResourceLand;
	private final KingdomSettings settings;
	private final Map<String, Optional<String>> cache = new ConcurrentHashMap<>();
	private final Map<String, Optional<BorderWin>> borderCache = new ConcurrentHashMap<>();
	private final Map<String, Map<Long, Integer>> reachCache = Collections.synchronizedMap(
		new LinkedHashMap<>(64, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, Map<Long, Integer>> eldest) {
				return size() > MAX_CACHED_REACHES;
			}
		});

	public FirstOwners(long worldSeed, SettlementSites sites, ResourceLands lands, boolean npcOwnsResourceLand,
			KingdomSettings settings) {
		this.worldSeed = worldSeed;
		this.sites = sites;
		this.lands = lands;
		this.npcOwnsResourceLand = npcOwnsResourceLand;
		this.settings = settings;
	}

	public Optional<String> siteCell(String resourceKey) {
		Optional<String> cached = cache.get(resourceKey);
		if (cached != null) {
			return cached;
		}
		Optional<String> computed = compute(resourceKey);
		cache.putIfAbsent(resourceKey, computed);
		return computed;
	}

	private Optional<String> compute(String resourceKey) {
		ResourceLand land = lands.byKey(resourceKey).orElse(null);
		if (land == null) {
			return Optional.empty();
		}
		Optional<BorderWin> win = borderWinner(land);
		if (win.isPresent() && settings.startResourceLands() > 0) {
			String cell = win.get().cell();
			if (isTopStartLand(cell, resourceKey)) {
				return Optional.of(cell);
			}
		}
		if (!npcOwnsResourceLand || (hash(worldSeed, resourceKey) & 1L) != 0L) {
			return Optional.empty();
		}
		long sumX = 0;
		long sumZ = 0;
		for (long packed : land.chunks()) {
			ChunkKey ck = ChunkKey.unpack(packed);
			sumX += (ck.x() << 4) + 8;
			sumZ += (ck.z() << 4) + 8;
		}
		int centerX = (int) Math.round((double) sumX / land.chunks().size());
		int centerZ = (int) Math.round((double) sumZ / land.chunks().size());
		int maxCells = Math.ceilDiv(MAX_NPC_DISTANCE, SettlementSites.CELL) + 1;
		return sites.nearest(centerX, centerZ, maxCells, SettlementSite::capital)
			.filter(capital -> Math.hypot(capital.x() - centerX, capital.z() - centerZ) <= MAX_NPC_DISTANCE)
			.map(capital -> capital.key().cellX() + ":" + capital.key().cellZ());
	}

	private boolean isTopStartLand(String cell, String resourceKey) {
		String[] parts = cell.split(":");
		int cellX = Integer.parseInt(parts[0]);
		int cellZ = Integer.parseInt(parts[1]);
		List<SettlementSite> cellSites = sites.inCell(cellX, cellZ);
		if (cellSites.isEmpty()) {
			return false;
		}
		Set<Long> cellReachChunks = new HashSet<>();
		for (SettlementSite site : cellSites) {
			cellReachChunks.addAll(reachOf(site).keySet());
		}
		Map<String, ResourceLand> candidates = new HashMap<>();
		for (long packed : cellReachChunks) {
			ChunkKey ck = ChunkKey.unpack(packed);
			for (int[] dir : DIRS) {
				int nx = ck.x() + dir[0];
				int nz = ck.z() + dir[1];
				long np = new ChunkKey(nx, nz).packed();
				if (!cellReachChunks.contains(np)) {
					lands.at(nx, nz).ifPresent(neighbor -> candidates.putIfAbsent(neighbor.key(), neighbor));
				}
			}
		}
		List<WonLand> won = new ArrayList<>();
		for (ResourceLand candidate : candidates.values()) {
			Optional<BorderWin> candidateWin = borderWinner(candidate);
			if (candidateWin.isPresent() && candidateWin.get().cell().equals(cell)) {
				won.add(new WonLand(candidate.key(), candidateWin.get().length()));
			}
		}
		won.sort(Comparator.comparingInt(WonLand::length).reversed().thenComparing(WonLand::key));
		int limit = Math.min(settings.startResourceLands(), won.size());
		for (int i = 0; i < limit; i++) {
			if (won.get(i).key().equals(resourceKey)) {
				return true;
			}
		}
		return false;
	}

	private Optional<BorderWin> borderWinner(ResourceLand land) {
		Optional<BorderWin> cached = borderCache.get(land.key());
		if (cached != null) {
			return cached;
		}
		int minCx = Integer.MAX_VALUE;
		int maxCx = Integer.MIN_VALUE;
		int minCz = Integer.MAX_VALUE;
		int maxCz = Integer.MIN_VALUE;
		for (long packed : land.chunks()) {
			ChunkKey ck = ChunkKey.unpack(packed);
			minCx = Math.min(minCx, ck.x());
			maxCx = Math.max(maxCx, ck.x());
			minCz = Math.min(minCz, ck.z());
			maxCz = Math.max(maxCz, ck.z());
		}
		int centerBlockX = ((minCx + maxCx) >> 1) * 16 + 8;
		int centerBlockZ = ((minCz + maxCz) >> 1) * 16 + 8;
		int halfSpanBlocks = Math.max(maxCx - minCx, maxCz - minCz) * 8 + MAX_REACH_CHUNKS * 16 + 32;
		Map<String, Map<Long, Integer>> reaches = new HashMap<>();
		for (SettlementSite site : sites.near(centerBlockX, centerBlockZ, halfSpanBlocks)) {
			reaches.put(site.key().text(), reachOf(site));
		}
		Map<String, Integer> counts = new HashMap<>();
		for (long packed : land.chunks()) {
			ChunkKey ck = ChunkKey.unpack(packed);
			for (int[] dir : DIRS) {
				int nx = ck.x() + dir[0];
				int nz = ck.z() + dir[1];
				long np = new ChunkKey(nx, nz).packed();
				if (land.chunks().contains(np) || lands.at(nx, nz).isPresent()) {
					continue;
				}
				Reach.owner(np, reaches).ifPresent(siteKey -> {
					SiteKey parsed = SiteKey.parse(siteKey);
					String cell = parsed.cellX() + ":" + parsed.cellZ();
					counts.merge(cell, 1, Integer::sum);
				});
			}
		}
		String bestCell = null;
		int bestLen = 0;
		for (Map.Entry<String, Integer> entry : counts.entrySet()) {
			int len = entry.getValue();
			String cell = entry.getKey();
			if (len > bestLen || (len == bestLen && bestCell != null && compareCells(cell, bestCell) < 0)) {
				bestLen = len;
				bestCell = cell;
			}
		}
		Optional<BorderWin> result = bestCell == null ? Optional.empty() : Optional.of(new BorderWin(bestCell, bestLen));
		borderCache.putIfAbsent(land.key(), result);
		return result;
	}

	private Map<Long, Integer> reachOf(SettlementSite site) {
		String key = site.key().text();
		Map<Long, Integer> cached = reachCache.get(key);
		if (cached != null) {
			return cached;
		}
		Map<Long, Integer> computed = Reach.from(new ReachSite(key, site.x(), site.z()), lands.sampler(),
			Reach.DEFAULT_MAX_COST);
		synchronized (reachCache) {
			Map<Long, Integer> raced = reachCache.get(key);
			if (raced != null) {
				return raced;
			}
			reachCache.put(key, computed);
			return computed;
		}
	}

	private static int compareCells(String a, String b) {
		String[] pa = a.split(":");
		String[] pb = b.split(":");
		int cmp = Integer.compare(Integer.parseInt(pa[0]), Integer.parseInt(pb[0]));
		return cmp != 0 ? cmp : Integer.compare(Integer.parseInt(pa[1]), Integer.parseInt(pb[1]));
	}

	private static long hash(long seed, String key) {
		long h = seed ^ 0x9E3779B97F4A7C15L;
		for (int i = 0; i < key.length(); i++) {
			h = (h ^ key.charAt(i)) * 0xBF58476D1CE4E5B9L;
			h ^= h >>> 30;
		}
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		return h ^ (h >>> 31);
	}
}
