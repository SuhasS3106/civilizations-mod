package io.github.suhass3106.civilizations.sim.military.battle;

public final class Reach {
	public static final double NO_LIMIT = 0;

	private Reach() {
	}

	public static int fighters(int own, int enemy, double frontWidth, int attackInterval) {
		int wanted = Math.min(own, enemy * forEachEnemy(attackInterval));
		return frontWidth == NO_LIMIT ? wanted : Math.min(wanted, (int) Math.floor(frontWidth));
	}

	public static int forEachEnemy(int attackInterval) {
		return Math.max(1, attackInterval / HitRules.PROTECTED_ABOVE);
	}
}
