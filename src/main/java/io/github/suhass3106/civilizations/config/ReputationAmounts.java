package io.github.suhass3106.civilizations.config;

import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;

public record ReputationAmounts(
	int trade,
	int golemRepair,
	int surfaceMobKill,
	int hurtVillager,
	int killVillager,
	int killGolem,
	int takeFromContainer,
	int brokenBlock
) {
	public ReputationAmounts(int trade, int golemRepair, int surfaceMobKill, int hurtVillager,
			int killVillager, int killGolem, int takeFromContainer) {
		this(trade, golemRepair, surfaceMobKill, hurtVillager, killVillager, killGolem, takeFromContainer, -1);
	}

	public int amount(ReputationEvent event) {
		return switch (event) {
			case TRADE -> trade;
			case GOLEM_REPAIR -> golemRepair;
			case SURFACE_MOB_KILL -> surfaceMobKill;
			case HURT_VILLAGER -> hurtVillager;
			case KILL_VILLAGER -> killVillager;
			case KILL_GOLEM -> killGolem;
			case TAKE_FROM_CONTAINER -> takeFromContainer;
			case BROKEN_BLOCK -> brokenBlock;
		};
	}
}
