package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup.Start;
import io.github.suhass3106.civilizations.sim.military.brain.Look;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.SplittableRandom;

public final class Arena {
	public static final int DECISION_TICKS = 10;
	private static final double ARROW_SPEED = 1.6;
	private static final double ARROW_SPREAD = 0.069;
	private static final double BEHIND_THE_TARGET = 4;
	private static final double BLOW_PUSH = 0.22;
	private static final double ARROW_PUSH = 0.29;
	private static final double BODY_HALF = 0.45;
	private static final double BELOW_THE_AIM = 0.6;
	private static final double ABOVE_THE_AIM = 1.2;
	private static final int AIM_TICKS = 10;
	private static final double SLOW = 0.6;
	private static final double SIDEWAYS = 0.42;
	private static final double BACKWARDS = 0.93;
	private static final double WORST_BALANCE = 1.5;
	private static final double FIST = 3;
	private static final int FIST_TICKS = 20;
	private static final double FIST_REACH = 2;
	private static final double AT_HOME = 1.5;

	private static final class Arrow {
		private final ArenaFighter archer;
		private final double stepX;
		private final double stepZ;
		private final double rise;
		private double x;
		private double z;
		private double left;
		private double flown;

		private Arrow(ArenaFighter archer, double angle, double rise, double distance) {
			this.rise = rise;
			this.archer = archer;
			this.x = archer.x;
			this.z = archer.z;
			this.stepX = Math.cos(angle) * ARROW_SPEED;
			this.stepZ = Math.sin(angle) * ARROW_SPEED;
			this.left = distance + BEHIND_THE_TARGET;
		}

		private double high() {
			return rise * flown;
		}
	}

	private record Strike(ArenaFighter attacker, ArenaFighter target, double damage, double push) {
	}

	private static final class Spirit {
		private final List<ArenaFighter> living = new ArrayList<>();
		private double morale = Squad.FULL_MORALE;

		private boolean isBeaten() {
			return living.isEmpty() || Morale.state(morale) == Morale.State.BROKEN;
		}

		private void settle(int enemies) {
			ArenaFighter leader = living.getFirst();
			for (ArenaFighter fighter : List.copyOf(living)) {
				if (!fighter.living()) {
					double balance = (double) enemies / living.size();
					morale += Morale.change(Morale.MoraleInput.losses(1.0 / living.size(), fighter == leader, false,
						Math.min(balance, WORST_BALANCE)));
					living.remove(fighter);
					fighter.setTarget(null);
				}
			}
		}
	}

	private final ArenaGround ground;
	private final ArenaMind[] minds;
	private final ArenaFighter[] all;
	private final List<Spirit> sides = List.of(new Spirit(), new Spirit());
	private final List<Arrow> arrows = new ArrayList<>();
	private final List<Strike> strikes = new ArrayList<>();
	private final SplittableRandom random;

	private Arena(ArenaSetup setup, ArenaMind red, ArenaMind blue, long seed) {
		this.ground = setup.ground();
		this.minds = new ArenaMind[] {red, blue};
		this.random = new SplittableRandom(seed);
		this.all = new ArenaFighter[setup.red().size() + setup.blue().size()];
		add(setup.red(), 0, 0);
		add(setup.blue(), 1, setup.red().size());
	}

	private void add(List<Start> starts, int side, int first) {
		for (int i = 0; i < starts.size(); i++) {
			ArenaFighter fighter = new ArenaFighter(first + i, side, starts.get(i));
			all[fighter.index] = fighter;
			sides.get(side).living.add(fighter);
		}
	}

	public static ArenaResult run(ArenaSetup setup, ArenaMind red, ArenaMind blue, long seed) {
		return new Arena(setup, red, blue, seed).run(setup.mostTicks());
	}

	private ArenaResult run(int mostTicks) {
		int tick = 0;
		while (tick < mostTicks && !sides.get(0).isBeaten() && !sides.get(1).isBeaten()) {
			for (ArenaFighter fighter : all) {
				if (fighter.living()) {
					think(fighter, tick);
					fighter.slide(ground, all);
					act(fighter);
				}
			}
			moveArrows();
			land();
			tick++;
		}
		return new ArenaResult(winner(), tick, Arrays.stream(all).map(ArenaFighter::fate).toList());
	}

	private int winner() {
		if (sides.get(0).isBeaten() == sides.get(1).isBeaten()) {
			return ArenaResult.NOBODY;
		}
		return sides.get(0).isBeaten() ? 1 : 0;
	}

	private void think(ArenaFighter fighter, int tick) {
		boolean weaponBecameReady = fighter.cooldown == 1;
		fighter.cooldown = Math.max(0, fighter.cooldown - 1);
		fighter.protectionTicks = Math.max(0, fighter.protectionTicks - 1);
		List<ArenaFighter> friends = sides.get(fighter.side).living;
		List<ArenaFighter> enemies = sides.get(1 - fighter.side).living;
		boolean targetIsGone = fighter.target == null || !fighter.target.living();
		boolean picksATarget = targetIsGone || (tick + fighter.index) % DECISION_TICKS == 0;
		ArenaFighter lastTarget = fighter.target;
		if (picksATarget) {
			fighter.setTarget(bestTarget(fighter, enemies));
		}
		if (picksATarget || weaponBecameReady) {
			fighter.aimedAt = isAimedAt(fighter, enemies);
			fighter.friendInFront = fighter.canShoot() && friendInFront(fighter, friends);
		}
		boolean lowersShield = !targetIsGone && fighter.action == ActionKind.BLOCK && fighter.canStrike(fighter.target);
		boolean weaponChanged = weaponBecameReady || fighter.weaponWasUsed;
		fighter.weaponWasUsed = false;
		if (fighter.target != lastTarget || weaponChanged || lowersShield
				|| (tick + fighter.index) % minds[fighter.side].decisionTicks() == 0) {
			choose(fighter, friends, enemies, tick);
		}
	}

	private static boolean isAimedAt(ArenaFighter fighter, List<ArenaFighter> enemies) {
		for (ArenaFighter enemy : enemies) {
			if (enemy.canShoot() && enemy.target == fighter && enemy.cooldown <= AIM_TICKS) {
				return true;
			}
		}
		return false;
	}

	private static boolean friendInFront(ArenaFighter fighter, List<ArenaFighter> friends) {
		ArenaFighter target = fighter.target;
		Look look = Look.at(fighter.x, fighter.z, target.x, target.z);
		for (ArenaFighter friend : friends) {
			if (friend != fighter
					&& look.isInLine(new Look.Friend(friend.x, friend.z, friend.healthPart()), target.x, target.z)) {
				return true;
			}
		}
		return false;
	}

	private void choose(ArenaFighter fighter, List<ArenaFighter> friends, List<ArenaFighter> enemies, int tick) {
		boolean seen = ground.sees(fighter.x, fighter.z, fighter.target.x, fighter.target.z);
		fighter.action = minds[fighter.side].act(new ArenaView(fighter, fighter.target, seen, friends, enemies, ground, tick));
		if (fighter.action == ActionKind.HELP) {
			fighter.setTarget(nearest(fighter, weakest(fighter, friends), enemies));
		}
		fighter.goalX = fighter.target.x;
		fighter.goalZ = fighter.target.z;
		fighter.wayIsStraight = ground.canWalkStraight(fighter.x, fighter.z, fighter.goalX, fighter.goalZ);
	}

	private static ArenaFighter bestTarget(ArenaFighter fighter, List<ArenaFighter> enemies) {
		ArenaFighter best = null;
		double lowest = Double.POSITIVE_INFINITY;
		for (ArenaFighter enemy : enemies) {
			double score = fighter.targetScore(enemy);
			if (score < lowest && fighter.mayTarget(enemy)) {
				best = enemy;
				lowest = score;
			}
		}
		return best == null ? fighter.nearestOf(enemies) : best;
	}

	private static ArenaFighter nearest(ArenaFighter fighter, ArenaFighter from, List<ArenaFighter> enemies) {
		ArenaFighter nearest = null;
		ArenaFighter nearestFree = null;
		double least = Double.POSITIVE_INFINITY;
		double leastFree = Double.POSITIVE_INFINITY;
		for (ArenaFighter enemy : enemies) {
			double distance = from.distance(enemy);
			if (distance < least) {
				nearest = enemy;
				least = distance;
			}
			if (distance < leastFree && fighter.mayTarget(enemy)) {
				nearestFree = enemy;
				leastFree = distance;
			}
		}
		return nearestFree == null ? nearest : nearestFree;
	}

	private static ArenaFighter weakest(ArenaFighter fighter, List<ArenaFighter> friends) {
		ArenaFighter weakest = fighter;
		for (ArenaFighter friend : friends) {
			if (friend != fighter && (weakest == fighter || friend.healthPart() < weakest.healthPart())) {
				weakest = friend;
			}
		}
		return weakest;
	}

	private void act(ArenaFighter fighter) {
		ArenaFighter target = fighter.target;
		double toX = target.x - fighter.x;
		double toZ = target.z - fighter.z;
		fighter.lookAt(target.x, target.z);
		fighter.shieldRaised = fighter.action == ActionKind.BLOCK;
		switch (fighter.action) {
			case HOLD -> goHome(fighter);
			case BLOCK -> { }
			case ATTACK, HELP -> attack(fighter, target, toX, toZ);
			case DODGE -> fighter.walk(-toZ, toX, SIDEWAYS, ground, all);
			case COVER -> takeCover(fighter, target);
			case BACK -> {
				ArenaFighter nearest = fighter.nearestOf(sides.get(1 - fighter.side).living);
				fighter.backTicks++;
				fighter.walk(fighter.x - nearest.x, fighter.z - nearest.z, BACKWARDS, ground, all);
			}
		}
		fighter.shieldTicks = fighter.shieldRaised ? fighter.shieldTicks + 1 : 0;
	}

	private void goHome(ArenaFighter fighter) {
		if (Vec3d.horizontalDistance(fighter.x, fighter.z, fighter.homeX, fighter.homeZ) > AT_HOME) {
			fighter.walk(fighter.homeX - fighter.x, fighter.homeZ - fighter.z, SLOW, ground, all);
		} else {
			fighter.idleTicks++;
		}
	}

	private void attack(ArenaFighter fighter, ArenaFighter target, double toX, double toZ) {
		double distance = Math.hypot(toX, toZ);
		if (fighter.canShoot()) {
			if (distance > fighter.combat.reach() || !ground.sees(fighter.x, fighter.z, target.x, target.z)) {
				fighter.approach(ground, all);
			} else if (fighter.friendInFront) {
				int way = fighter.index % 2 == 0 ? 1 : -1;
				fighter.walk(-toZ * way, toX * way, SIDEWAYS, ground, all);
			} else if (fighter.cooldown == 0) {
				shoot(fighter, toX, toZ);
			}
			return;
		}
		double reach = fighter.ranged ? FIST_REACH : fighter.combat.reach();
		if (distance > reach || !ground.clearLine(fighter.x, fighter.z, target.x, target.z)) {
			fighter.shieldRaised = fighter.aimedAt;
			fighter.approach(ground, all);
		} else if (fighter.cooldown > 0) {
			fighter.shieldRaised = true;
		} else if (target.protectionTicks <= HitRules.PROTECTED_ABOVE) {
			strikes.add(new Strike(fighter, target, fighter.ranged ? FIST : damage(fighter), BLOW_PUSH));
			fighter.cooldown = fighter.ranged ? FIST_TICKS : fighter.combat.attackInterval();
			fighter.weaponWasUsed = true;
		}
	}

	private double offset() {
		return (random.nextDouble() - random.nextDouble()) * ARROW_SPREAD;
	}

	private static double damage(ArenaFighter fighter) {
		return fighter.combat.attackDamage() + fighter.combat.extraDamage();
	}

	private void shoot(ArenaFighter archer, double toX, double toZ) {
		archer.ammunition--;
		archer.shots++;
		archer.cooldown = archer.combat.attackInterval();
		archer.weaponWasUsed = true;
		arrows.add(new Arrow(archer, Math.atan2(toZ, toX) + offset(), offset(), Math.hypot(toX, toZ)));
	}

	private void takeCover(ArenaFighter fighter, ArenaFighter target) {
		if (!ground.sees(fighter.x, fighter.z, target.x, target.z)) {
			return;
		}
		ground.coverNear(fighter.x, fighter.z, target.x, target.z).ifPresentOrElse(
			cover -> fighter.walk(cover.x() - fighter.x, cover.z() - fighter.z, SLOW, ground, all),
			() -> fighter.walk(fighter.x - target.x, fighter.z - target.z, SLOW, ground, all));
	}

	private void moveArrows() {
		for (Iterator<Arrow> each = arrows.iterator(); each.hasNext();) {
			if (moveIsLast(each.next())) {
				each.remove();
			}
		}
	}

	private boolean moveIsLast(Arrow arrow) {
		ArenaFighter hit = firstBody(arrow);
		double toX = hit == null ? arrow.x + arrow.stepX : hit.x;
		double toZ = hit == null ? arrow.z + arrow.stepZ : hit.z;
		if (!ground.canStand(toX, toZ) || !ground.clearLine(arrow.x, arrow.z, toX, toZ)) {
			return true;
		}
		double high = arrow.high();
		if (hit != null && high >= -BELOW_THE_AIM && high <= ABOVE_THE_AIM) {
			strikes.add(new Strike(arrow.archer, hit, damage(arrow.archer), ARROW_PUSH));
			return true;
		}
		arrow.x += arrow.stepX;
		arrow.z += arrow.stepZ;
		arrow.left -= ARROW_SPEED;
		arrow.flown += ARROW_SPEED;
		return arrow.left <= 0 || high < -BELOW_THE_AIM;
	}

	private ArenaFighter firstBody(Arrow arrow) {
		ArenaFighter first = null;
		double nearest = ARROW_SPEED * ARROW_SPEED;
		for (ArenaFighter body : all) {
			if (body == arrow.archer || !body.living()) {
				continue;
			}
			double dx = body.x - arrow.x;
			double dz = body.z - arrow.z;
			double along = dx * arrow.stepX + dz * arrow.stepZ;
			double across = Math.abs(dx * arrow.stepZ - dz * arrow.stepX);
			if (along >= 0 && along <= nearest && across <= BODY_HALF * ARROW_SPEED) {
				first = body;
				nearest = along;
			}
		}
		return first;
	}

	private void land() {
		if (strikes.isEmpty()) {
			return;
		}
		for (Strike strike : strikes) {
			land(strike);
		}
		strikes.clear();
		int first = sides.get(0).living.size();
		sides.get(0).settle(sides.get(1).living.size());
		sides.get(1).settle(first);
	}

	private void land(Strike strike) {
		ArenaFighter attacker = strike.attacker;
		double lost = strike.target.take(strike.damage, attacker.x, attacker.z, strike.push).healthLost();
		if (strike.target.side == attacker.side) {
			attacker.hitsOnFriends++;
		} else {
			attacker.hits++;
			attacker.damage += lost;
		}
	}
}
