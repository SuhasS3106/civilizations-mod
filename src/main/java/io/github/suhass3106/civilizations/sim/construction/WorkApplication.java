package io.github.suhass3106.civilizations.sim.construction;

public final class WorkApplication {
	public enum Kind {
		SKIP,
		SET,
		SET_AND_CREDIT
	}

	public record Action(Kind kind, String credit) {
		static final Action SKIP = new Action(Kind.SKIP, null);
		static final Action SET = new Action(Kind.SET, null);
	}

	private WorkApplication() {
	}

	public static Action decide(WorkItem item, String current) {
		return decide(item, current, false);
	}

	public static Action decide(WorkItem item, String current, boolean trackedScaffolding) {
		if (current.equals(item.targetBlock())) {
			return Action.SKIP;
		}
		if (trackedScaffolding) {
			return Action.SET;
		}
		boolean sameId = item.expectedBlock() != null && idOf(current).equals(idOf(item.expectedBlock()));
		return switch (item.kind()) {
			case CLEAR -> sameId ? credit(current) : Action.SKIP;
			case LEVEL -> sameId && ConstructionPlanner.AIR.equals(item.targetBlock()) ? credit(current) : Action.SET;
			case SALVAGE -> sameId ? credit(current) : Action.SET;
			case PLACE, REMOVE -> Action.SET;
		};
	}

	private static Action credit(String current) {
		return new Action(Kind.SET_AND_CREDIT, idOf(current));
	}

	private static String idOf(String block) {
		int bracket = block.indexOf('[');
		return bracket < 0 ? block : block.substring(0, bracket);
	}
}
