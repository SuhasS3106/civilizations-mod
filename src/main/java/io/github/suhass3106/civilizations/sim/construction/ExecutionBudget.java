package io.github.suhass3106.civilizations.sim.construction;

public final class ExecutionBudget {
	public record ExecutionSettings(int catchUpPerTick, int nearTicksPerItem, int nearCatchUpThreshold,
			int nearCatchUpSpeed) {
	}

	private ExecutionBudget() {
	}

	public static int itemsThisTick(int backlog, boolean playerNear, int builders, long tick, ExecutionSettings s) {
		if (backlog <= 0) {
			return 0;
		}
		if (!playerNear) {
			return Math.min(backlog, s.catchUpPerTick());
		}
		int interval = backlog > s.nearCatchUpThreshold()
			? Math.max(1, s.nearTicksPerItem() / Math.max(1, s.nearCatchUpSpeed()))
			: Math.max(1, s.nearTicksPerItem());
		return tick % interval == 0 ? Math.min(backlog, Math.max(1, builders)) : 0;
	}
}
