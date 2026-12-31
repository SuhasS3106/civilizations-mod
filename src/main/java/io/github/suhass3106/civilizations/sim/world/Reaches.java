package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Reaches {
	private static final int MAX_CACHED_SITES = 512;

	private final WorldSampler sampler;
	private final int maxCost;
	private final Map<ReachSite, Map<Long, Integer>> cache = Collections.synchronizedMap(
		new LinkedHashMap<>(64, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<ReachSite, Map<Long, Integer>> eldest) {
				return size() > MAX_CACHED_SITES;
			}
		});

	public Reaches(WorldSampler sampler, int maxCost) {
		this.sampler = sampler;
		this.maxCost = maxCost;
	}

	public int radius() {
		return maxCost / Reach.STEP_COST + 2;
	}

	public Map<Long, Integer> of(ReachSite site) {
		Map<Long, Integer> cached = cache.get(site);
		if (cached != null) {
			return cached;
		}
		Map<Long, Integer> computed = Reach.from(site, sampler, maxCost);
		Map<Long, Integer> raced = cache.putIfAbsent(site, computed);
		return raced != null ? raced : computed;
	}
}
