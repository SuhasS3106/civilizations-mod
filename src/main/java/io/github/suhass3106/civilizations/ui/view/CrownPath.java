package io.github.suhass3106.civilizations.ui.view;

import java.util.Locale;

public record CrownPath(Step step, int missing, int percent) {
	public enum Step {
		NO_KINGDOM,
		REPAIR,
		EARN,
		READY;

		public String textKey() {
			return "civilizations.precrown.step." + name().toLowerCase(Locale.ROOT);
		}
	}

	public static CrownPath of(boolean hasKingdom, int reputation, int threshold, boolean eligible) {
		if (!hasKingdom) {
			return new CrownPath(Step.NO_KINGDOM, 0, 0);
		}
		if (eligible) {
			return new CrownPath(Step.READY, 0, 100);
		}
		if (reputation < 0) {
			return new CrownPath(Step.REPAIR, -reputation, Meters.percent(-(long) reputation, threshold));
		}
		return new CrownPath(Step.EARN, threshold - reputation, Meters.percent(reputation, threshold));
	}
}
