package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.battle.Hit;
import io.github.suhass3106.civilizations.sim.military.battle.HitResult;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;

public final class ArenaFighter {
	public static final double WIDTH = 0.6;
	private static final int NO_CELL = -1;
	private static final double[] TURNS = {0, Math.PI / 4, -Math.PI / 4, Math.PI / 2, -Math.PI / 2};

	final int index;
	final int side;
	final CombatValues combat;
	final boolean ranged;
	final double speed;
	double x;
	double z;
	double lookX;
	double lookZ;
	double health;
	double lastDamage;
	int protectionTicks;
	int cooldown;
	int ammunition;
	ActionKind action = ActionKind.HOLD;
	ArenaFighter target;
	boolean wayIsStraight;
	double goalX;
	double goalZ;
	double damage;
	int hits;
	int hitsOnFriends;
	int shots;
	int idleTicks;
	int backTicks;

	ArenaFighter(int index, int side, ArenaSetup.Start start) {
		this.index = index;
		this.side = side;
		this.combat = start.combat();
		this.ranged = start.ranged();
		this.speed = start.speed();
		this.x = start.x();
		this.z = start.z();
		this.ammunition = start.ammunition();
		this.health = combat.maxHealth();
	}

	public int side() {
		return side;
	}

	public double x() {
		return x;
	}

	public double z() {
		return z;
	}

	public double lookX() {
		return lookX;
	}

	public double lookZ() {
		return lookZ;
	}

	public double healthPart() {
		return Math.max(0, health / combat.maxHealth());
	}

	public CombatValues combat() {
		return combat;
	}

	public int cooldown() {
		return cooldown;
	}

	public int ammunition() {
		return ammunition;
	}

	public ActionKind action() {
		return action;
	}

	public boolean canShoot() {
		return ranged && ammunition > 0;
	}

	public boolean living() {
		return health > 0;
	}

	public double distance(ArenaFighter other) {
		return Math.hypot(other.x - x, other.z - z);
	}

	void lookAt(double atX, double atZ) {
		double length = Math.hypot(atX - x, atZ - z);
		if (length > 0) {
			lookX = (atX - x) / length;
			lookZ = (atZ - z) / length;
		}
	}

	boolean looksAt(double atX, double atZ) {
		return lookX * (atX - x) + lookZ * (atZ - z) > 0;
	}

	HitResult take(double damageOfHit, double fromX, double fromZ) {
		HitResult result = HitRules.apply(new Hit(damageOfHit, looksAt(fromX, fromZ), 0), combat, lastDamage,
			protectionTicks, action == ActionKind.BLOCK);
		lastDamage = result.lastDamage();
		protectionTicks = result.protectionTicks();
		health -= result.healthLost();
		return result;
	}

	void walk(double directionX, double directionZ, ArenaGround ground, ArenaFighter[] all) {
		double length = Math.hypot(directionX, directionZ);
		if (length == 0) {
			return;
		}
		double stepX = directionX / length * speed;
		double stepZ = directionZ / length * speed;
		for (double turn : TURNS) {
			double cos = Math.cos(turn);
			double sin = Math.sin(turn);
			double toX = x + stepX * cos - stepZ * sin;
			double toZ = z + stepX * sin + stepZ * cos;
			if (ground.canStep(x, z, toX, toZ) && isFree(toX, toZ, all)) {
				x = toX;
				z = toZ;
				return;
			}
		}
	}

	void approach(ArenaGround ground, ArenaFighter[] all) {
		int cell = wayIsStraight ? NO_CELL : ground.nextCell(x, z, goalX, goalZ);
		if (cell == NO_CELL) {
			walk(target.x - x, target.z - z, ground, all);
		} else {
			walk(ground.middleX(cell) - x, ground.middleZ(cell) - z, ground, all);
		}
	}

	private boolean isFree(double toX, double toZ, ArenaFighter[] all) {
		for (ArenaFighter other : all) {
			if (other != this && other.living()) {
				double now = square(other.x - x, other.z - z);
				double then = square(other.x - toX, other.z - toZ);
				if (then < WIDTH * WIDTH && then < now) {
					return false;
				}
			}
		}
		return true;
	}

	private static double square(double dx, double dz) {
		return dx * dx + dz * dz;
	}

	ArenaResult.Fate fate() {
		return new ArenaResult.Fate(side, healthPart(), x, z, damage, hits, hitsOnFriends, shots, idleTicks, backTicks);
	}
}
