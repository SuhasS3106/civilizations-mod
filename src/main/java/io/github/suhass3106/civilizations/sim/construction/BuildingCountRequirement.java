package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;

public record BuildingCountRequirement(String building, int min) implements Requirement {
	@Override
	public boolean isMet(Village village) {
		return village.buildings.stream().filter(b -> b.definitionId().equals(building)).count() >= min;
	}
}
