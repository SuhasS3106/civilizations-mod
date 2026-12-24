package io.github.suhass3106.civilizations.sim.military.battle;

import java.util.concurrent.TimeUnit;

public final class WorkBudget {
	private long nanosLeft;

	private WorkBudget(long nanos) {
		nanosLeft = nanos;
	}

	public static WorkBudget ofMillis(long millis) {
		return new WorkBudget(TimeUnit.MILLISECONDS.toNanos(millis));
	}

	public static WorkBudget unlimited() {
		return new WorkBudget(Long.MAX_VALUE);
	}

	boolean isUsed() {
		return nanosLeft <= 0;
	}

	void use(long nanos) {
		nanosLeft -= nanos;
	}
}
