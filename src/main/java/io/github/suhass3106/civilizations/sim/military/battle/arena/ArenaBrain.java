package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.brain.Brain;
import io.github.suhass3106.civilizations.sim.military.brain.Look;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import java.util.EnumSet;
import java.util.Set;

public record ArenaBrain(Brain close, Brain shooter, ArenaOrder order, long seed) implements ArenaMind {
	@Override
	public int decisionTicks() {
		return close.level().decisionTicks();
	}

	@Override
	public ActionKind act(ArenaView view) {
		Brain brain = view.self().canShoot() ? shooter : close;
		return brain.choose(ArenaSenses.of(view, order, seed), permitted(view, brain));
	}

	private Set<ActionKind> permitted(ArenaView view, Brain brain) {
		Set<ActionKind> permitted = EnumSet.of(ActionKind.HOLD, ActionKind.ATTACK, ActionKind.DODGE);
		ArenaFighter self = view.self();
		if (self.combat().shield() && !self.canStrike(view.target())) {
			permitted.add(ActionKind.BLOCK);
		}
		if (brain.level().knowsTheGround() && (!view.targetSeen()
				|| view.ground().coverNear(self.x(), self.z(), view.target().x(), view.target().z()).isPresent())) {
			permitted.add(ActionKind.COVER);
		}
		ArenaFighter nearest = view.nearest();
		boolean mustKeepDistance = !nearest.canShoot() && self.distance(nearest) <= Look.SHOOTER_BACKS_AWAY;
		if (!order.strict() && (!self.canShoot() || mustKeepDistance)) {
			permitted.add(ActionKind.BACK);
		}
		if (view.friends().size() > 1) {
			permitted.add(ActionKind.HELP);
		}
		return permitted;
	}
}
