package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class Calibration {
	public static final int DISTANCES = 5;

	public record Values(double contact, List<Double> hitChance, double shieldShare, double gapTicks, double blastCount,
			double closingTicks) {
		public static final Values FIRST = new Values(0.8, List.of(0.8, 0.7, 0.6, 0.5, 0.4), 0.3, 5, 1, 100);

		public Values {
			hitChance = List.copyOf(hitChance);
			if (hitChance.size() != DISTANCES) {
				throw new IllegalArgumentException("a hit chance needs " + DISTANCES + " distances: " + hitChance);
			}
		}

		public double hitChanceAt(double distance, List<Double> distances) {
			if (distances.size() != DISTANCES || distance <= distances.getFirst()) {
				return hitChance.getFirst();
			}
			for (int i = 1; i < DISTANCES; i++) {
				double far = distances.get(i);
				if (distance <= far) {
					double near = distances.get(i - 1);
					double part = (distance - near) / (far - near);
					return hitChance.get(i - 1) + part * (hitChance.get(i) - hitChance.get(i - 1));
				}
			}
			return hitChance.getLast();
		}
	}

	public record ClassValues(Set<Zone> reaches, Map<Ground, Values> grounds) {
		public ClassValues {
			reaches = Set.copyOf(reaches);
			grounds = Map.copyOf(grounds);
			if (!grounds.containsKey(Ground.OPEN)) {
				throw new IllegalArgumentException("a calibration needs open ground");
			}
		}
	}

	public static final Calibration FIRST = new Calibration(Map.of(WeaponClass.CLOSE_COMBAT,
		new ClassValues(Set.of(Zone.FRONT, Zone.SUPPORT), Map.of(Ground.OPEN, Values.FIRST))), message -> { });

	private final Map<WeaponClass, ClassValues> known = new EnumMap<>(WeaponClass.class);

	public Calibration(Map<WeaponClass, ClassValues> measured, Consumer<String> log) {
		if (measured.isEmpty()) {
			throw new IllegalArgumentException("a calibration needs a weapon class");
		}
		for (WeaponClass weaponClass : WeaponClass.values()) {
			WeaponClass nearest = nearest(measured.keySet(), weaponClass);
			if (nearest != weaponClass) {
				log.accept("The weapon class " + weaponClass + " has no calibration; it uses " + nearest);
			}
			known.put(weaponClass, measured.get(nearest));
		}
	}

	private static WeaponClass nearest(Set<WeaponClass> measured, WeaponClass wanted) {
		WeaponClass best = null;
		for (WeaponClass candidate : WeaponClass.values()) {
			if (measured.contains(candidate) && (best == null || Math.abs(candidate.ordinal() - wanted.ordinal())
				< Math.abs(best.ordinal() - wanted.ordinal()))) {
				best = candidate;
			}
		}
		return best;
	}

	public Values of(WeaponClass weaponClass, Ground ground) {
		Map<Ground, Values> grounds = known.get(weaponClass).grounds();
		return grounds.getOrDefault(ground, grounds.get(Ground.OPEN));
	}

	public boolean reaches(WeaponClass weaponClass, Zone zone) {
		return known.get(weaponClass).reaches().contains(zone);
	}
}
