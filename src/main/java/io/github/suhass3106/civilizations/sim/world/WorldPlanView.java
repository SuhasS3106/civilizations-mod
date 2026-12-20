package io.github.suhass3106.civilizations.sim.world;

public interface WorldPlanView {
	SettlementSites sites();

	ResourceLands lands();

	FirstOwners firstOwners();

	WorldSampler sampler();
}
