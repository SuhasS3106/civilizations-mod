package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.brain.Look;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntPredicate;

public final class SoldierSenses {
	private static final double FULL_EXPERIENCE = 100;
	private static final double FULL_FATIGUE = 100;
	private static final double SHOOTER_REACH = 16;
	private static final double CLOSE_REACH = 2.5;
	private static final double EYES = 1.6;
	private static final double[] COVER_DISTANCES = {2, 5};
	private static final int COVER_DIRECTIONS = 8;

	private SoldierSenses() {
	}

	public static NetworkMind.Around of(Squad squad, Soldier self, SquadPlan plan, List<Enemy> foes, OptionalInt claim,
			SquadGround ground, boolean looksForCover, boolean targetSeen, double underFire, IntPredicate aimsAtMe) {
		Vec3d place = self.position;
		List<Enemy> nearest = foes.stream()
			.sorted(Comparator.comparingDouble((Enemy foe) -> flat(foe.place(), place))).toList();
		Enemy target = nearest.stream().filter(foe -> claim.isPresent() && foe.id() == claim.getAsInt()).findFirst()
			.orElse(nearest.getFirst());
		Look look = Look.at(place.x(), place.z(), target.place().x(), target.place().z());
		List<Soldier> friends = squad.members.stream().filter(friend -> !friend.id.equals(self.id)).toList();
		List<Look.Friend> friendsSeen = friends.stream()
			.map(friend -> new Look.Friend(friend.position.x(), friend.position.z(), friend.healthPart)).toList();
		Optional<Vec3d> cover = looksForCover ? cover(ground, place, target.place()) : Optional.empty();
		double strength = (double) squad.members.size() / (squad.members.size() + foes.size());
		Senses senses = new Senses(self(squad, self, underFire), duty(squad, self, plan, look, claim.isPresent()),
			nearest.stream().limit(Senses.FOES).map(foe -> look.foe(foe.place().x(), foe.place().z(), foe.healthPart(),
				foe.kind().shoots() ? SHOOTER_REACH : CLOSE_REACH, aimsAtMe.test(foe.id()))).toList(),
			look.friends(friendsSeen, target.place().x(), target.place().z()),
			look.land(place.y() - target.place().y(), cover.map(found -> new Look.Place(found.x(), found.z())), !targetSeen),
			new Senses.Group(squad.morale / Squad.FULL_MORALE, strength, look.openSide(friendsSeen), 0));
		return new NetworkMind.Around(senses, squad.strict, !targetSeen, cover,
			friends.stream().min(Comparator.comparingDouble(friend -> friend.healthPart)).map(friend -> friend.position));
	}

	private static Senses.Self self(Squad squad, Soldier self, double underFire) {
		CombatValues combat = self.combat;
		return new Senses.Self(self.healthPart, combat.armour() / Look.FULL_ARMOUR, squad.fatigue / FULL_FATIGUE,
			self.experience / FULL_EXPERIENCE, self.experience / FULL_EXPERIENCE,
			1 - (double) self.attackCooldown / Math.max(1, combat.attackInterval()),
			combat.shoots() ? self.ammunition / Look.MOST_AMMUNITION : 0, underFire);
	}

	private static Senses.Duty duty(Squad squad, Soldier self, SquadPlan plan, Look look, boolean hasClaim) {
		if (squad.order.type().equals(Order.ATTACK) || hasClaim && !squad.strict) {
			return look.attack(squad.strict);
		}
		Vec3d post = plan.places().getOrDefault(self.id, self.position);
		return look.hold(squad.strict, post.x(), post.z());
	}

	private static double flat(Vec3d a, Vec3d b) {
		return a.subtract(b).horizontalLength();
	}

	static Optional<Vec3d> cover(SquadGround ground, Vec3d place, Vec3d danger) {
		for (double distance : COVER_DISTANCES) {
			for (int i = 0; i < COVER_DIRECTIONS; i++) {
				double angle = 2 * Math.PI * i / COVER_DIRECTIONS;
				Vec3d flat = place.add(new Vec3d(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
				Vec3d found = new Vec3d(flat.x(), ground.height(flat), flat.z());
				if (ground.canStand(found) && ground.hides(found, danger, EYES)) {
					return Optional.of(found);
				}
			}
		}
		return Optional.empty();
	}
}
