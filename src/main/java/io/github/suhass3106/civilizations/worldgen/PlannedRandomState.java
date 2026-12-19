package io.github.suhass3106.civilizations.worldgen;

import org.jspecify.annotations.Nullable;

public interface PlannedRandomState {
	@Nullable PlannedLevel civ$planned();

	void civ$plan(PlannedLevel planned);
}
