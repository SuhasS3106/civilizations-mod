package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class KnownEnemies {
	public static final int LOOK_TICKS = 10;
	public static final int FORGET_TICKS = 600;

	public record Enemy(int id, Vec3d place, long seenTick, double healthPart, Kind kind, double danger) {
		public static Enemy normal(int id, Vec3d place, long tick) {
			return new Enemy(id, place, tick, 1, Kind.NORMAL, 0);
		}

		public long age(long tick) {
			return tick - seenTick;
		}

		public boolean inSight(long tick) {
			return age(tick) <= LOOK_TICKS;
		}
	}

	public record Kind(boolean strong, boolean explodes, boolean flies, boolean shoots, boolean hero,
			boolean hasASpear, boolean hasAGun) {
		public static final Kind NORMAL = new Kind(false, false, false, false);

		public Kind(boolean strong, boolean explodes, boolean flies, boolean shoots, boolean hero, boolean hasASpear) {
			this(strong, explodes, flies, shoots, hero, hasASpear, false);
		}

		public Kind(boolean strong, boolean explodes, boolean flies, boolean shoots, boolean hero) {
			this(strong, explodes, flies, shoots, hero, false);
		}

		public Kind(boolean strong, boolean explodes, boolean flies, boolean shoots) {
			this(strong, explodes, flies, shoots, false);
		}
	}

	private final Map<Integer, Enemy> known = new TreeMap<>();

	public void see(Enemy enemy) {
		known.put(enemy.id(), enemy);
	}

	public void forget(int id) {
		known.remove(id);
	}

	public void forgetOld(long tick) {
		known.values().removeIf(enemy -> enemy.age(tick) > FORGET_TICKS);
	}

	public Optional<Enemy> get(int id) {
		return Optional.ofNullable(known.get(id));
	}

	public Collection<Enemy> all() {
		return List.copyOf(known.values());
	}

	public List<Enemy> inSight(long tick) {
		return known.values().stream().filter(enemy -> enemy.inSight(tick)).toList();
	}

	public List<Enemy> lost(long tick) {
		return known.values().stream().filter(enemy -> !enemy.inSight(tick)).toList();
	}

	public boolean isEmpty() {
		return known.isEmpty();
	}
}
