package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;

public sealed interface Requirement permits BuildingCountRequirement {
	boolean isMet(Village village);
}
