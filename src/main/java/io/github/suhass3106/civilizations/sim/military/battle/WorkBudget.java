package io.github.suhass3106.civilizations.sim.military.battle;

import java.util.concurrent.TimeUnit;

public final class WorkBudget {
	private long nanosLeft;

	private WorkBudget(long nanos) {
		nanosLeft = nanos;
	}

	public static WorkBudget ofMillis(long millis) {
		return ofNanos(TimeUnit.MILLISECONDS.toNanos(millis));
	}

	static WorkBudget ofNanos(long nanos) {
		return new WorkBudget(nanos);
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
