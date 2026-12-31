package io.github.suhass3106.civilizations.sim.world;

public record FakePlan(SettlementSites sites, ResourceLands lands, Deposits deposits, WorldSampler sampler)
		implements WorldPlanView {
	public FakePlan(long seed, WorldSampler sampler) {
		this(seed, sampler, new SettlementSites(seed, sampler));
	}

	private FakePlan(long seed, WorldSampler sampler, SettlementSites sites) {
		this(sites, new ResourceLands(seed, sampler, sites), new Deposits(seed, sampler, sites), sampler);
	}
}
