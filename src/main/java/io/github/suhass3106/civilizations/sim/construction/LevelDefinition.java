package io.github.suhass3106.civilizations.sim.construction;

import java.util.List;

public record LevelDefinition(String template, List<Cost> cost, List<Requirement> requires, Effects effects) {
	public LevelDefinition {
		cost = List.copyOf(cost);
		requires = List.copyOf(requires);
	}
}
