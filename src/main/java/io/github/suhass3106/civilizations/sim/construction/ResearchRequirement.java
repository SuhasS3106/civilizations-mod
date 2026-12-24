package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;

public record ResearchRequirement(String topic) implements Requirement {
	@Override
	public boolean isMet(Village village) {
		return false;
	}
}
