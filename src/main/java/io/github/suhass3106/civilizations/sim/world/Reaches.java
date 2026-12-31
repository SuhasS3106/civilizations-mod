package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import java.util.Map;

public final class Reaches {
	private static final int MAX_CACHED_SITES = 512;

	private final WorldSampler sampler;
	private final int maxCost;
	private final RecentMap<ReachSite, Map<Long, Integer>> cache = new RecentMap<>(MAX_CACHED_SITES);

	public Reaches(WorldSampler sampler, int maxCost) {
		this.sampler = sampler;
		this.maxCost = maxCost;
	}

	public int radius() {
		return maxCost / Reach.STEP_COST + 2;
	}

	public Map<Long, Integer> of(ReachSite site) {
		return cache.get(site, missing -> Reach.from(missing, sampler, maxCost));
	}
}
