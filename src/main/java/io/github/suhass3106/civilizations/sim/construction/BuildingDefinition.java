package io.github.suhass3106.civilizations.sim.construction;

import java.util.List;
import java.util.Optional;

public record BuildingDefinition(String id, String category, List<LevelDefinition> levels, int buffer) {
	public BuildingDefinition {
		levels = List.copyOf(levels);
	}

	public Optional<LevelDefinition> level(int number) {
		if (number < 1 || number > levels.size()) {
			return Optional.empty();
		}
		return Optional.of(levels.get(number - 1));
	}
}
