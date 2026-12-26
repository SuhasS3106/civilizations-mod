package io.github.suhass3106.civilizations.sim.military.tactic;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public record PlanPhase(String id, Map<String, String> tasksByCapability, List<Condition> done,
		List<Condition> failed, int maximumTicks) {
	public static final Set<String> CAPABILITIES = Set.of(Groups.ALL, Groups.CLOSE, Groups.RANGED, Groups.ARTILLERY,
		Groups.VEHICLES, Groups.SHIPS, Groups.AIRCRAFT, Groups.MAIN, Groups.SIDE);
	public static final Set<String> TASKS = Set.of(StrategyStep.HOLD, StrategyStep.HIDE, StrategyStep.ATTACK,
		StrategyStep.CHARGE, StrategyStep.GO_TO_THE_SIDE, StrategyStep.GO_BACK, StrategyStep.BOMBARD,
		StrategyStep.SUPPORT, StrategyStep.SCOUT, StrategyStep.LAND, StrategyStep.CAMP);

	public PlanPhase {
		tasksByCapability = Map.copyOf(tasksByCapability);
		done = List.copyOf(done);
		failed = List.copyOf(failed);
	}

	String task(String group) {
		String task = tasksByCapability.get(group);
		if (task != null) {
			return task;
		}
		return group.equals(Groups.ARTILLERY) ? StrategyStep.BOMBARD
			: tasksByCapability.getOrDefault(Groups.ALL, StrategyStep.HOLD);
	}

	public Optional<String> problem() {
		return unknown("capability", tasksByCapability.keySet().stream(), CAPABILITIES)
			.or(() -> unknown("task", tasksByCapability.values().stream(), TASKS))
			.or(() -> unknown("condition", Stream.concat(done.stream(), failed.stream()).map(Condition::kind),
				Condition.OF_A_PHASE));
	}

	private Optional<String> unknown(String what, Stream<String> found, Set<String> known) {
		return found.filter(name -> !known.contains(name)).sorted().findFirst()
			.map(name -> "The phase " + id + " has the unknown " + what + " " + name);
	}
}
