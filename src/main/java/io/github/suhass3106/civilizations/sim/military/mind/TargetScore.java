package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Kind;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class TargetScore {
	private static final double HEALTH = 4;
	private static final double DANGER = 8;
	private static final double OTHER_CLAIM = 3;
	private static final double CURRENT = 6;
	private static final double SHOOTER = 12;
	private static final double SPEAR = 10;

	private TargetScore() {
	}

	public static double of(Vec3d soldier, Enemy enemy, int otherClaims, boolean current) {
		return enemy.place().subtract(soldier).length()
			+ enemy.healthPart() * HEALTH
			- enemy.danger() * DANGER
			+ otherClaims * OTHER_CLAIM
			- (current ? CURRENT : 0);
	}

	static double forARider(Kind enemy) {
		return (enemy.hasASpear() ? SPEAR : 0) - (enemy.shoots() ? SHOOTER : 0);
	}
}
