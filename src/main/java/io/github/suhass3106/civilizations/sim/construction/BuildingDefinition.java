package io.github.suhass3106.civilizations.sim.construction;

import java.util.List;

public record BuildingDefinition(String id, String category, List<LevelDefinition> levels, int buffer) {
	public BuildingDefinition {
		levels = List.copyOf(levels);
	}
}
