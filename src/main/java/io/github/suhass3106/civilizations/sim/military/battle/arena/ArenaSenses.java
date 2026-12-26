package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.brain.Look;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

public final class ArenaSenses {
	private static final double LEAST_MORALE = 0.5;

	private ArenaSenses() {
	}

	public static List<Look.Friend> friends(ArenaView view) {
		return view.friends().stream().filter(friend -> friend != view.self())
			.map(friend -> new Look.Friend(friend.x(), friend.z(), friend.healthPart())).toList();
	}

	public static Senses of(ArenaView view, ArenaOrder order, long seed) {
		ArenaFighter self = view.self();
		ArenaFighter target = view.target();
		Look look = Look.at(self.x(), self.z(), target.x(), target.z());
		List<Look.Friend> friends = friends(view);
		SplittableRandom traits = new SplittableRandom(seed * 31 + self.index);
		double interval = Math.max(1, self.combat().attackInterval());
		Senses.Self own = new Senses.Self(self.healthPart(), self.combat().armour() / Look.FULL_ARMOUR,
			traits.nextDouble(), traits.nextDouble(), traits.nextDouble(), 1 - self.cooldown() / interval,
			self.ammunition() / Look.MOST_AMMUNITION, (double) self.protectionTicks / HitRules.PROTECTION_TICKS);
		Senses.Duty duty = order.attacks() ? look.attack(order.strict())
			: look.hold(order.strict(), self.homeX(), self.homeZ());
		List<Senses.Foe> foes = view.enemies().stream()
			.sorted(Comparator.comparingDouble(self::distance)).limit(Senses.FOES)
			.map(foe -> look.foe(foe.x(), foe.z(), foe.healthPart(), foe.combat().reach(), foe.target == self))
			.toList();
		Optional<Look.Place> cover = view.ground().coverNear(self.x(), self.z(), target.x(), target.z());
		double high = view.ground().height(self.x(), self.z()) - view.ground().height(target.x(), target.z());
		double strength = (double) view.friends().size() / (view.friends().size() + view.enemies().size());
		return new Senses(own, duty, foes, look.friends(friends, target.x(), target.z()),
			look.land(high, cover, !view.targetSeen()),
			new Senses.Group(LEAST_MORALE + traits.nextDouble() * LEAST_MORALE, strength, look.openSide(friends), 0));
	}
}
