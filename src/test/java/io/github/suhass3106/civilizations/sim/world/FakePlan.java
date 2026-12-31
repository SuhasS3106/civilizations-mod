package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;

public final class FakePlan implements WorldPlanView {
	private final WorldSampler sampler;
	private final SettlementSites sites;
	private final ResourceLands lands;
	private final Deposits deposits;
	private final FirstOwners firstOwners;

	public FakePlan(long seed, WorldSampler sampler) {
		this.sampler = sampler;
		sites = new SettlementSites(seed, sampler);
		lands = new ResourceLands(seed, sampler, sites);
		deposits = new Deposits(seed, sampler, sites);
		firstOwners = new FirstOwners(seed, sites, lands, false, KingdomSettings.defaults());
	}

	@Override
	public SettlementSites sites() {
		return sites;
	}

	@Override
	public ResourceLands lands() {
		return lands;
	}

	@Override
	public Deposits deposits() {
		return deposits;
	}

	@Override
	public FirstOwners firstOwners() {
		return firstOwners;
	}

	@Override
	public WorldSampler sampler() {
		return sampler;
	}
}
