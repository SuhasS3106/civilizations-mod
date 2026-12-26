package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.battle.Hit;
import io.github.suhass3106.civilizations.sim.military.battle.HitResult;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.military.mind.TargetScore;
import java.util.List;

public final class ArenaFighter {
	public static final double WIDTH = 0.6;
	private static final int NO_CELL = -1;
	private static final int SHIELD_DELAY = 5;
	private static final int PUSH_TICKS = 10;
	private static final double PUSH_LEFT = 0.87;
	private static final int TICKS_FOR_ONE_ATTACKER = 10;
	private static final double[] TURNS = {0, Math.PI / 4, -Math.PI / 4, Math.PI / 2, -Math.PI / 2};

	final int index;
	final int side;
	final CombatValues combat;
	final boolean ranged;
	final double speed;
	final double homeX;
	final double homeZ;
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
	boolean shieldRaised;
	int shieldTicks;
	int attackers;
	private double pushX;
	private double pushZ;
	private int pushTicks;
	boolean aimedAt;
	boolean friendInFront;
	boolean weaponWasUsed;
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
		this.homeX = start.x();
		this.homeZ = start.z();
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

	public double homeX() {
		return homeX;
	}

	public double homeZ() {
		return homeZ;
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

	public boolean canStrike(ArenaFighter enemy) {
		return cooldown == 0 && distance(enemy) <= combat.reach();
	}

	public double distance(ArenaFighter other) {
		return distanceFrom(other.x, other.z);
	}

	public double distanceFrom(double atX, double atZ) {
		return Math.hypot(atX - x, atZ - z);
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

	HitResult take(double damageOfHit, double fromX, double fromZ, double push) {
		boolean wasProtected = protectionTicks > HitRules.PROTECTED_ABOVE;
		HitResult result = HitRules.apply(new Hit(damageOfHit, looksAt(fromX, fromZ), 0), combat, lastDamage,
			protectionTicks, shieldTicks > SHIELD_DELAY);
		lastDamage = result.lastDamage();
		protectionTicks = result.protectionTicks();
		health -= result.healthLost();
		if (!result.blocked() && !result.stoppedByProtection() && !wasProtected) {
			startPush(fromX, fromZ, push);
		}
		return result;
	}

	private void startPush(double fromX, double fromZ, double push) {
		double length = Math.hypot(x - fromX, z - fromZ);
		if (length > 0) {
			pushX = (x - fromX) / length * push;
			pushZ = (z - fromZ) / length * push;
			pushTicks = PUSH_TICKS;
		}
	}

	void slide(ArenaGround ground, ArenaFighter[] all) {
		if (pushTicks == 0) {
			return;
		}
		pushTicks--;
		if (ground.canStep(x, z, x + pushX, z + pushZ) && isFree(x + pushX, z + pushZ, all)) {
			x += pushX;
			z += pushZ;
		}
		pushX *= PUSH_LEFT;
		pushZ *= PUSH_LEFT;
	}

	ArenaFighter nearestOf(List<ArenaFighter> enemies) {
		ArenaFighter nearest = null;
		double least = Double.POSITIVE_INFINITY;
		for (ArenaFighter enemy : enemies) {
			double distance = distance(enemy);
			if (distance < least) {
				nearest = enemy;
				least = distance;
			}
		}
		return nearest;
	}

	double targetScore(ArenaFighter enemy) {
		boolean isCurrent = enemy == target;
		return TargetScore.of(distance(enemy), enemy.healthPart(), isCurrent ? enemy.attackers - 1 : enemy.attackers)
			- (isCurrent ? TargetScore.toKeep(combat.shoots()) : 0);
	}

	boolean mayTarget(ArenaFighter enemy) {
		int most = Math.max(1, combat.attackInterval() / TICKS_FOR_ONE_ATTACKER);
		return enemy == target || enemy.attackers < most;
	}

	void setTarget(ArenaFighter enemy) {
		if (target != null) {
			target.attackers--;
		}
		target = enemy;
		if (enemy != null) {
			enemy.attackers++;
		}
	}

	void walk(double directionX, double directionZ, double speedPart, ArenaGround ground, ArenaFighter[] all) {
		double length = Math.hypot(directionX, directionZ);
		if (length == 0 || pushTicks > 0) {
			return;
		}
		double stepX = directionX / length * speed * speedPart;
		double stepZ = directionZ / length * speed * speedPart;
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
			walk(target.x - x, target.z - z, 1, ground, all);
		} else {
			walk(ground.middleX(cell) - x, ground.middleZ(cell) - z, 1, ground, all);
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
