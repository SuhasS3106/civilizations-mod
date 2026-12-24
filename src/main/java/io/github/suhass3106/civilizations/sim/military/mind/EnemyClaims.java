package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiPredicate;

public final class EnemyClaims {
	private static final int PROTECTION_TICKS = 10;
	private static final int FOR_A_STRONG_ENEMY = 2;

	private static final double ROUNDING = 1.0e-6;

	private final Map<SoldierId, Integer> claims = new HashMap<>();
	private final Map<SoldierId, Double> shares = new HashMap<>();

	public static double share(int attackInterval) {
		return 1.0 / max(attackInterval, false);
	}

	public static int max(int attackInterval, boolean strong) {
		return Math.max(1, attackInterval / PROTECTION_TICKS) + (strong ? FOR_A_STRONG_ENEMY : 0);
	}

	public OptionalInt of(SoldierId soldier) {
		Integer enemy = claims.get(soldier);
		return enemy == null ? OptionalInt.empty() : OptionalInt.of(enemy);
	}

	public int count(int enemy) {
		return (int) claims.values().stream().filter(claimed -> claimed == enemy).count();
	}

	public boolean free(Soldier soldier, Enemy enemy) {
		double own = share(soldier.combat.attackInterval());
		shares.put(soldier.id, own);
		double others = claims.entrySet().stream()
			.filter(entry -> entry.getValue() == enemy.id() && !entry.getKey().equals(soldier.id))
			.mapToDouble(entry -> shares.getOrDefault(entry.getKey(), own))
			.sum();
		double most = 1 + (enemy.kind().strong() ? FOR_A_STRONG_ENEMY * own : 0);
		return others + own <= most + ROUNDING;
	}

	public boolean claim(Soldier soldier, Enemy enemy) {
		if (!free(soldier, enemy)) {
			return false;
		}
		claims.put(soldier.id, enemy.id());
		return true;
	}

	public void release(SoldierId soldier) {
		claims.remove(soldier);
	}

	public void dead(int enemy) {
		claims.values().removeIf(claimed -> claimed == enemy);
	}

	public void give(SoldierId from, SoldierId to) {
		Integer enemy = claims.remove(from);
		if (enemy != null) {
			claims.put(to, enemy);
		}
	}

	public void assign(List<Soldier> soldiers, Collection<Enemy> enemies, BiPredicate<Soldier, Enemy> permitted) {
		List<Soldier> nearestFirst = soldiers.stream()
			.sorted(Comparator.comparingDouble((Soldier soldier) -> distanceToNearest(soldier, enemies))
				.thenComparing(soldier -> soldier.id.villageId())
				.thenComparing(soldier -> soldier.id.citizenId()))
			.toList();
		for (Soldier soldier : nearestFirst) {
			best(soldier, enemies, permitted).ifPresentOrElse(enemy -> claims.put(soldier.id, enemy.id()),
				() -> release(soldier.id));
		}
	}

	private Optional<Enemy> best(Soldier soldier, Collection<Enemy> enemies, BiPredicate<Soldier, Enemy> permitted) {
		OptionalInt current = of(soldier.id);
		return enemies.stream()
			.filter(enemy -> free(soldier, enemy) && permitted.test(soldier, enemy))
			.min(Comparator.comparingDouble(enemy -> TargetScore.of(soldier.position, enemy,
				othersOn(soldier.id, enemy.id()), current.isPresent() && current.getAsInt() == enemy.id())));
	}

	private int othersOn(SoldierId soldier, int enemy) {
		return (int) claims.entrySet().stream()
			.filter(entry -> entry.getValue() == enemy && !entry.getKey().equals(soldier))
			.count();
	}

	private static double distanceToNearest(Soldier soldier, Collection<Enemy> enemies) {
		return enemies.stream().mapToDouble(enemy -> enemy.place().subtract(soldier.position).length()).min().orElse(0);
	}
}
