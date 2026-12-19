package io.github.suhass3106.civilizations.sim.construction;

import java.util.List;
import java.util.stream.Stream;

public record LevelDefinition(String template, List<String> variants, List<Cost> cost, List<Requirement> requires,
		Effects effects) {
	public LevelDefinition {
		variants = List.copyOf(variants);
		cost = List.copyOf(cost);
		requires = List.copyOf(requires);
	}

	public LevelDefinition(String template, List<Cost> cost, List<Requirement> requires, Effects effects) {
		this(template, List.of(), cost, requires, effects);
	}

	public List<String> templates() {
		return Stream.concat(Stream.of(template), variants.stream()).toList();
	}
}
