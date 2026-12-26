package io.github.suhass3106.civilizations.sim.military.tactic;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record Strategy(String id, String topic, List<StrategyStep> steps, Appeal appeal, BattlePlan plan) {
	public static final String NO_TOPIC = "";

	public Strategy(String id, String topic, List<StrategyStep> steps) {
		this(id, topic, steps, Appeal.NONE, BattlePlan.NONE);
	}

	public Strategy {
		steps = List.copyOf(steps);
	}

	public Set<String> groups() {
		Set<String> groups = new LinkedHashSet<>();
		steps.forEach(step -> groups.add(step.group()));
		groups.addAll(plan.capabilities());
		return groups;
	}

	public List<StrategyStep> stepsOf(String group) {
		return steps.stream().filter(step -> step.group().equals(group)).toList();
	}
}
