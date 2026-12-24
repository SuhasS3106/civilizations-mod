package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup.Start;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.SplittableRandom;

public final class Arena {
	public static final int DECISION_TICKS = 10;
	private static final double ARROW_SPEED = 1.6;
	private static final double ARROW_SPREAD = 0.04;
	private static final double BODY_HALF = 0.4;
	private static final double FIST = 3;
	private static final int FIST_TICKS = 20;
	private static final double FIST_REACH = 2;
	private static final double[] COVER_DISTANCES = {2, 5};
	private static final int COVER_DIRECTIONS = 8;

	private static final class Arrow {
		private final ArenaFighter archer;
		private final double stepX;
		private final double stepZ;
		private double x;
		private double z;
		private double left;

		private Arrow(ArenaFighter archer, double angle) {
			this.archer = archer;
			this.x = archer.x;
			this.z = archer.z;
			this.stepX = Math.cos(angle) * ARROW_SPEED;
			this.stepZ = Math.sin(angle) * ARROW_SPEED;
			this.left = archer.combat.reach();
		}
	}

	private record Strike(ArenaFighter attacker, ArenaFighter target, double damage) {
	}

	private final ArenaGround ground;
	private final ArenaMind[] minds;
	private final ArenaFighter[] all;
	private final List<List<ArenaFighter>> living = List.of(new ArrayList<>(), new ArrayList<>());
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
			living.get(side).add(fighter);
		}
	}

	public static ArenaResult run(ArenaSetup setup, ArenaMind red, ArenaMind blue, long seed) {
		return new Arena(setup, red, blue, seed).run(setup.mostTicks());
	}

	private ArenaResult run(int mostTicks) {
		int tick = 0;
		while (tick < mostTicks && !living.get(0).isEmpty() && !living.get(1).isEmpty()) {
			for (ArenaFighter fighter : all) {
				if (fighter.living()) {
					think(fighter, tick);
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
		if (living.get(0).isEmpty() == living.get(1).isEmpty()) {
			return ArenaResult.NOBODY;
		}
		return living.get(0).isEmpty() ? 1 : 0;
	}

	private void think(ArenaFighter fighter, int tick) {
		fighter.cooldown = Math.max(0, fighter.cooldown - 1);
		fighter.protectionTicks = Math.max(0, fighter.protectionTicks - 1);
		boolean targetIsGone = fighter.target == null || !fighter.target.living();
		if (!targetIsGone && (tick + fighter.index) % DECISION_TICKS != 0) {
			return;
		}
		List<ArenaFighter> friends = living.get(fighter.side);
		List<ArenaFighter> enemies = living.get(1 - fighter.side);
		fighter.target = nearest(fighter, enemies);
		boolean seen = ground.sees(fighter.x, fighter.z, fighter.target.x, fighter.target.z);
		fighter.action = minds[fighter.side].act(new ArenaView(fighter, fighter.target, seen, friends, enemies, ground, tick));
		if (fighter.action == ActionKind.HELP) {
			fighter.target = nearest(weakest(fighter, friends), enemies);
		}
		fighter.goalX = fighter.target.x;
		fighter.goalZ = fighter.target.z;
		fighter.wayIsStraight = ground.canWalkStraight(fighter.x, fighter.z, fighter.goalX, fighter.goalZ);
	}

	private static ArenaFighter nearest(ArenaFighter fighter, List<ArenaFighter> others) {
		ArenaFighter nearest = others.getFirst();
		for (ArenaFighter other : others) {
			if (fighter.distance(other) < fighter.distance(nearest)) {
				nearest = other;
			}
		}
		return nearest;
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
		switch (fighter.action) {
			case HOLD -> fighter.idleTicks++;
			case BLOCK -> { }
			case ATTACK, HELP -> attack(fighter, target, toX, toZ);
			case DODGE -> fighter.walk(-toZ, toX, ground, all);
			case COVER -> takeCover(fighter, target);
			case BACK -> {
				fighter.backTicks++;
				fighter.walk(-toX, -toZ, ground, all);
			}
		}
	}

	private void attack(ArenaFighter fighter, ArenaFighter target, double toX, double toZ) {
		double distance = Math.hypot(toX, toZ);
		if (fighter.canShoot()) {
			if (fighter.cooldown > 0) {
				return;
			}
			if (distance <= fighter.combat.reach() && ground.sees(fighter.x, fighter.z, target.x, target.z)) {
				shoot(fighter, toX, toZ);
			} else {
				fighter.approach(ground, all);
			}
			return;
		}
		double reach = fighter.ranged ? FIST_REACH : fighter.combat.reach();
		if (distance > reach || !ground.clearLine(fighter.x, fighter.z, target.x, target.z)) {
			fighter.approach(ground, all);
		} else if (fighter.cooldown == 0) {
			strikes.add(new Strike(fighter, target, fighter.ranged ? FIST : damage(fighter)));
			fighter.cooldown = fighter.ranged ? FIST_TICKS : fighter.combat.attackInterval();
		}
	}

	private static double damage(ArenaFighter fighter) {
		return fighter.combat.attackDamage() + fighter.combat.extraDamage();
	}

	private void shoot(ArenaFighter archer, double toX, double toZ) {
		archer.ammunition--;
		archer.shots++;
		archer.cooldown = archer.combat.attackInterval();
		arrows.add(new Arrow(archer, Math.atan2(toZ, toX) + (random.nextDouble() - random.nextDouble()) * ARROW_SPREAD));
	}

	private void takeCover(ArenaFighter fighter, ArenaFighter target) {
		if (!ground.sees(fighter.x, fighter.z, target.x, target.z)) {
			return;
		}
		for (double distance : COVER_DISTANCES) {
			for (int i = 0; i < COVER_DIRECTIONS; i++) {
				double angle = 2 * Math.PI * i / COVER_DIRECTIONS;
				double x = fighter.x + Math.cos(angle) * distance;
				double z = fighter.z + Math.sin(angle) * distance;
				if (ground.canStand(x, z) && !ground.sees(x, z, target.x, target.z)) {
					fighter.walk(x - fighter.x, z - fighter.z, ground, all);
					return;
				}
			}
		}
		fighter.walk(fighter.x - target.x, fighter.z - target.z, ground, all);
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
		if (hit != null) {
			strikes.add(new Strike(arrow.archer, hit, damage(arrow.archer)));
			return true;
		}
		arrow.x = toX;
		arrow.z = toZ;
		arrow.left -= ARROW_SPEED;
		return arrow.left <= 0;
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
		living.forEach(side -> side.removeIf(fighter -> !fighter.living()));
	}

	private void land(Strike strike) {
		ArenaFighter attacker = strike.attacker;
		double lost = strike.target.take(strike.damage, attacker.x, attacker.z).healthLost();
		if (strike.target.side == attacker.side) {
			attacker.hitsOnFriends++;
		} else {
			attacker.hits++;
			attacker.damage += lost;
		}
	}
}
