package io.github.suhass3106.civilizations.sim.construction;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public record BuildingDefinition(String id, String category, List<LevelDefinition> levels, int buffer,
		Optional<Waterside> waterside) {
	public static final String CAMP = "camp";

	public record Waterside(int waterLine, int depth) {
	}

	public BuildingDefinition {
		levels = List.copyOf(levels);
	}

	public BuildingDefinition(String id, String category, List<LevelDefinition> levels, int buffer) {
		this(id, category, levels, buffer, Optional.empty());
	}

	public boolean isCamp() {
		return category.equals(CAMP);
	}

	public BuildingDefinition withTopics(Set<String> finished) {
		return new BuildingDefinition(id, category, levels.stream().map(level -> level.withTopics(finished)).toList(), buffer,
			waterside);
	}

	public Optional<LevelDefinition> level(int number) {
		if (number < 1 || number > levels.size()) {
			return Optional.empty();
		}
		return Optional.of(levels.get(number - 1));
	}
}
