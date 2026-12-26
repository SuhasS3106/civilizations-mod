package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.mind.KnownEnemies.Enemy;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.BiPredicate;

public final class EnemyClaims {
	private static final int PROTECTION_TICKS = 10;
	private static final int FOR_A_STRONG_ENEMY = 2;
	private static final double HERO_FIRST = 100;

	private static final double ROUNDING = 1.0e-6;

	private final Map<SoldierId, Integer> claims = new HashMap<>();
	private final Map<Integer, Set<SoldierId>> attackers = new HashMap<>();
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
		return attackersOf(enemy).size();
	}

	private Set<SoldierId> attackersOf(int enemy) {
		return attackers.getOrDefault(enemy, Set.of());
	}

	public boolean free(Soldier soldier, Enemy enemy) {
		double own = share(soldier.combat.attackInterval());
		shares.put(soldier.id, own);
		if (sharesTheHero(soldier, enemy)) {
			return true;
		}
		double others = 0;
		for (SoldierId attacker : attackersOf(enemy.id())) {
			others += attacker.equals(soldier.id) ? 0 : shares.getOrDefault(attacker, own);
		}
		double most = 1 + (enemy.kind().strong() ? FOR_A_STRONG_ENEMY * own : 0);
		return others + own <= most + ROUNDING;
	}

	private static boolean sharesTheHero(Soldier soldier, Enemy enemy) {
		return enemy.kind().hero() && soldier.combat.shoots();
	}

	public boolean claim(Soldier soldier, Enemy enemy) {
		if (!free(soldier, enemy)) {
			return false;
		}
		put(soldier.id, enemy.id());
		return true;
	}

	private void put(SoldierId soldier, int enemy) {
		release(soldier);
		claims.put(soldier, enemy);
		attackers.computeIfAbsent(enemy, id -> new HashSet<>()).add(soldier);
	}

	public void release(SoldierId soldier) {
		Integer enemy = claims.remove(soldier);
		if (enemy == null) {
			return;
		}
		Set<SoldierId> left = attackers.get(enemy);
		left.remove(soldier);
		if (left.isEmpty()) {
			attackers.remove(enemy);
		}
	}

	public void dead(int enemy) {
		Set<SoldierId> free = attackers.remove(enemy);
		if (free != null) {
			claims.keySet().removeAll(free);
		}
	}

	public void give(SoldierId from, SoldierId to) {
		Integer enemy = claims.get(from);
		if (enemy != null) {
			release(from);
			put(to, enemy);
		}
	}

	public void assign(List<Soldier> soldiers, Collection<Enemy> enemies, BiPredicate<Soldier, Enemy> permitted) {
		Map<SoldierId, Double> distances = new HashMap<>();
		soldiers.forEach(soldier -> distances.put(soldier.id, distanceToNearest(soldier, enemies)));
		List<Soldier> nearestFirst = soldiers.stream()
			.sorted(Comparator.comparingDouble((Soldier soldier) -> distances.get(soldier.id))
				.thenComparing(soldier -> soldier.id.villageId())
				.thenComparing(soldier -> soldier.id.citizenId()))
			.toList();
		for (Soldier soldier : nearestFirst) {
			best(soldier, enemies, permitted).ifPresentOrElse(enemy -> put(soldier.id, enemy.id()),
				() -> release(soldier.id));
		}
	}

	private Optional<Enemy> best(Soldier soldier, Collection<Enemy> enemies, BiPredicate<Soldier, Enemy> permitted) {
		int current = claims.getOrDefault(soldier.id, Integer.MIN_VALUE);
		Enemy best = null;
		double lowest = Double.POSITIVE_INFINITY;
		for (Enemy enemy : enemies) {
			double score = TargetScore.of(soldier.position, enemy, othersOn(soldier.id, enemy.id()))
				- (current == enemy.id() ? TargetScore.toKeep(soldier.combat.shoots()) : 0)
				- (sharesTheHero(soldier, enemy) ? HERO_FIRST : 0)
				+ (soldier.rides ? TargetScore.forARider(enemy.kind()) : 0);
			if (score < lowest && free(soldier, enemy) && permitted.test(soldier, enemy)) {
				best = enemy;
				lowest = score;
			}
		}
		return Optional.ofNullable(best);
	}

	private int othersOn(SoldierId soldier, int enemy) {
		Set<SoldierId> all = attackersOf(enemy);
		return all.size() - (all.contains(soldier) ? 1 : 0);
	}

	private static double distanceToNearest(Soldier soldier, Collection<Enemy> enemies) {
		return enemies.stream().mapToDouble(enemy -> enemy.place().subtract(soldier.position).length()).min().orElse(0);
	}
}
