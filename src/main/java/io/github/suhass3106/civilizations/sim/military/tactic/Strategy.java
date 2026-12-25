package io.github.suhass3106.civilizations.sim.military.tactic;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record Strategy(String id, String topic, List<StrategyStep> steps) {
	public static final String NO_TOPIC = "";

	public Strategy {
		steps = List.copyOf(steps);
	}

	public Set<String> groups() {
		Set<String> groups = new LinkedHashSet<>();
		steps.forEach(step -> groups.add(step.group()));
		return groups;
	}

	public List<StrategyStep> stepsOf(String group) {
		return steps.stream().filter(step -> step.group().equals(group)).toList();
	}
}
