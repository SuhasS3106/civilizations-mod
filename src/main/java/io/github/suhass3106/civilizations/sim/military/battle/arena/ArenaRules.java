package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.military.mind.RuleMind;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;

public record ArenaRules(ArenaOrder order) implements ArenaMind {
	@Override
	public ActionKind act(ArenaView view) {
		ArenaFighter self = view.self();
		double distance = view.distance();
		if (!order.attacks() && view.target().distanceFrom(self.homeX(), self.homeZ())
				> Math.max(SquadMind.LEASH, self.combat().reach())) {
			return ActionKind.HOLD;
		}
		if (self.canShoot()) {
			return shoot(view, distance);
		}
		boolean waits = self.cooldown() > 0 && distance <= self.combat().reach();
		return waits && self.combat().shield() ? ActionKind.BLOCK : ActionKind.ATTACK;
	}

	private static ActionKind shoot(ArenaView view, double distance) {
		ArenaFighter self = view.self();
		boolean mayShoot = self.cooldown() == 0 && distance <= self.combat().reach() && view.targetSeen()
			&& !self.friendInFront;
		return !mayShoot && self.distance(view.nearest()) < RuleMind.TOO_NEAR ? ActionKind.BACK : ActionKind.ATTACK;
	}
}
