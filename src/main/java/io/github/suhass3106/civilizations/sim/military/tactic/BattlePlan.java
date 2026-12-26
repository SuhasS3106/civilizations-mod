package io.github.suhass3106.civilizations.sim.military.tactic;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public record BattlePlan(List<PlanPhase> phases) {
	public static final BattlePlan NONE = new BattlePlan(List.of());

	public BattlePlan {
		phases = List.copyOf(phases);
	}

	public boolean isEmpty() {
		return phases.isEmpty();
	}

	Set<String> capabilities() {
		Set<String> capabilities = new TreeSet<>();
		phases.forEach(phase -> capabilities.addAll(phase.tasksByCapability().keySet()));
		return capabilities;
	}

	boolean isPossible(BattlefieldView view) {
		return capabilities().stream().allMatch(capability -> view.has(capability, capabilities()));
	}
}
