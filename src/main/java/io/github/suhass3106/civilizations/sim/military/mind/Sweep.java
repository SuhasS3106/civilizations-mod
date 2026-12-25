package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public final class Sweep {
	public static final double WIDTH = 8;

	private Sweep() {
	}

	public static boolean sweeps(WeaponType weapon) {
		return weapon.gun().isPresent() && weapon.meanInterval() < HitRules.PROTECTED_ABOVE;
	}

	public static List<Integer> targets(Enemy claimed, Collection<Enemy> inSight, int shotsFired) {
		List<Integer> near = inSight.stream()
			.filter(enemy -> enemy.id() == claimed.id() || enemy.place().subtract(claimed.place()).length() <= WIDTH)
			.sorted(Comparator.comparingDouble((Enemy enemy) -> enemy.place().x() + enemy.place().z())
				.thenComparingInt(Enemy::id))
			.map(Enemy::id).toList();
		return near.isEmpty() ? List.of(claimed.id()) : List.of(near.get(Math.floorMod(shotsFired, near.size())),
			claimed.id());
	}
}
