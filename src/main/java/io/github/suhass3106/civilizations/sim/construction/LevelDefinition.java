package io.github.suhass3106.civilizations.sim.construction;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public record LevelDefinition(String template, List<String> variants, List<Cost> cost, List<Requirement> requires,
		Effects effects, Optional<Double> strength) {
	public LevelDefinition {
		variants = List.copyOf(variants);
		cost = List.copyOf(cost);
		requires = List.copyOf(requires);
	}

	public LevelDefinition(String template, List<String> variants, List<Cost> cost, List<Requirement> requires,
			Effects effects) {
		this(template, variants, cost, requires, effects, Optional.empty());
	}

	public LevelDefinition(String template, List<Cost> cost, List<Requirement> requires, Effects effects) {
		this(template, List.of(), cost, requires, effects);
	}

	LevelDefinition withTopics(Set<String> finished) {
		return new LevelDefinition(template, variants, cost,
			requires.stream().filter(r -> !(r instanceof ResearchRequirement research && finished.contains(research.topic())))
				.toList(),
			effects, strength);
	}

	public List<String> templates() {
		return Stream.concat(Stream.of(template), variants.stream()).toList();
	}
}
