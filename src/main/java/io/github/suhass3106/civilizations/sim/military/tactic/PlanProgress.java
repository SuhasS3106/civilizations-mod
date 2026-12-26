package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.tactic.Tactic.Part;
import java.util.Map;

public record PlanProgress(int phase, long sinceTick, boolean failed) {
	public enum Outcome {
		CONTINUE,
		NEXT,
		FAILED,
		COMPLETE
	}

	static PlanProgress start(long tick) {
		return new PlanProgress(0, tick, false);
	}

	PlanProgress next(long tick) {
		return new PlanProgress(phase + 1, tick, false);
	}

	PlanProgress asFailed() {
		return new PlanProgress(phase, sinceTick, true);
	}

	PlanPhase of(BattlePlan plan) {
		return plan.phases().get(Math.min(phase, plan.phases().size() - 1));
	}

	Outcome advance(BattlePlan plan, BattlefieldView view, Map<Integer, Part> parts, long tick) {
		PlanPhase now = of(plan);
		boolean lost = now.tasksByCapability().keySet().stream()
			.anyMatch(capability -> !capability.equals(Groups.AIRCRAFT)
				&& parts.values().stream().noneMatch(part -> part.group().equals(capability)));
		if (failed || lost || now.failed().stream().anyMatch(condition -> isMet(condition, now, view, parts, tick))) {
			return Outcome.FAILED;
		}
		boolean ends = now.done().stream().anyMatch(condition -> isMet(condition, now, view, parts, tick))
			|| tick - sinceTick >= now.maximumTicks();
		if (!ends) {
			return Outcome.CONTINUE;
		}
		return phase >= plan.phases().size() - 1 ? Outcome.COMPLETE : Outcome.NEXT;
	}

	private boolean isMet(Condition condition, PlanPhase now, BattlefieldView view, Map<Integer, Part> parts, long tick) {
		return switch (condition.kind()) {
			case Condition.ENEMY_NEAR -> view.friends().stream()
				.filter(squad -> !squad.members.isEmpty())
				.anyMatch(squad -> view.distance(squad) <= condition.value());
			case Condition.ARRIVED -> view.friends().stream().filter(squad -> parts.containsKey(squad.id))
				.allMatch(squad -> Strategies.isAtItsPlace(now.task(parts.get(squad.id).group()), parts.get(squad.id),
					squad, view, tick));
			case Condition.FRIENDS_FIGHT -> view.friends().stream()
				.anyMatch(squad -> squad.report.state() == SquadReport.State.FIGHTING);
			case Condition.MORALE_BELOW -> view.friends().stream().filter(squad -> !squad.members.isEmpty())
				.mapToDouble(squad -> squad.morale).average().orElse(0) < condition.value();
			case Condition.TICKS -> tick - sinceTick >= condition.value();
			case Condition.CHANCE_BELOW -> view.chance() < condition.value();
			case Condition.ENEMY_SUPPRESSED -> view.suppressedEnemies(tick) >= condition.value();
			case Condition.ENEMY_ADVANCES -> view.enemies().stream().anyMatch(KnownBattlefield::advances);
			case Condition.AIR_WON -> !view.sky().enemy();
			case Condition.GUNS_EMPTY -> view.gunsAreEmpty();
			default -> false;
		};
	}
}
