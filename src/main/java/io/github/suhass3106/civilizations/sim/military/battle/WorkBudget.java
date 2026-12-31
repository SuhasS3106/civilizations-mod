package io.github.suhass3106.civilizations.sim.military.battle;

public final class WorkBudget {
	private long fighterStepsLeft;

	private WorkBudget(long fighterSteps) {
		fighterStepsLeft = fighterSteps;
	}

	public static WorkBudget ofFighterSteps(long fighterSteps) {
		return new WorkBudget(fighterSteps);
	}

	public static WorkBudget unlimited() {
		return new WorkBudget(Long.MAX_VALUE);
	}

	boolean isUsed() {
		return fighterStepsLeft <= 0;
	}

	void use(long fighterSteps) {
		fighterStepsLeft -= fighterSteps;
	}
}
