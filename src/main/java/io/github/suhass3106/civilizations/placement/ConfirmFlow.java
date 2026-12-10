package io.github.suhass3106.civilizations.placement;

import java.util.List;

public final class ConfirmFlow {
	public enum Step {
		SEND,
		SEND_DEMOLISH,
		ARM,
		REFUSE
	}

	public static final String OVERLAPS_BUILDING = "OVERLAPS_BUILDING";

	private ConfirmFlow() {
	}

	public static Step onConfirm(List<String> problems, int overlapped, boolean armed) {
		if (problems.isEmpty()) {
			return Step.SEND;
		}
		if (problems.size() == 1 && problems.get(0).equals(OVERLAPS_BUILDING) && overlapped > 0) {
			return armed ? Step.SEND_DEMOLISH : Step.ARM;
		}
		return Step.REFUSE;
	}
}
