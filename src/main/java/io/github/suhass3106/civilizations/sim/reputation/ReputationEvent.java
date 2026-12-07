package io.github.suhass3106.civilizations.sim.reputation;

public enum ReputationEvent {
	TRADE(2),
	GOLEM_REPAIR(5),
	SURFACE_MOB_KILL(3),
	HURT_VILLAGER(-10),
	KILL_VILLAGER(-50),
	KILL_GOLEM(-30),
	TAKE_FROM_CONTAINER(-5);

	private final int amount;

	ReputationEvent(int amount) {
		this.amount = amount;
	}

	public int amount() {
		return amount;
	}
}
