package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public record WeaponChange(OptionalDouble damage, OptionalInt interval, OptionalDouble reach, OptionalInt shots,
		OptionalInt reloadTicks, OptionalDouble goodRange, OptionalDouble spreadAimed) {
	public static final WeaponChange NONE = new WeaponChange(OptionalDouble.empty(), OptionalInt.empty(),
		OptionalDouble.empty(), OptionalInt.empty(), OptionalInt.empty(), OptionalDouble.empty(),
		OptionalDouble.empty());

	public boolean isEmpty() {
		return damage.isEmpty() && interval.isEmpty() && reach.isEmpty() && shots.isEmpty()
			&& reloadTicks.isEmpty() && goodRange.isEmpty() && spreadAimed.isEmpty();
	}

	public WeaponType applyTo(WeaponType weapon) {
		if (isEmpty()) {
			return weapon;
		}
		double newDamage = damage.orElse(weapon.damage());
		int newInterval = interval.orElse(weapon.interval());
		double newReach = reach.orElse(weapon.reach());
		List<Double> newHits = weapon.hitDistances();
		if (reach.isPresent() && weapon.reach() > 0) {
			double scale = newReach / weapon.reach();
			newHits = weapon.hitDistances().stream().map(d -> d * scale).toList();
		}
		Optional<GunStats> newGun = weapon.gun().map(g -> new GunStats(
			g.id(), damage.orElse(g.damage()), g.pellets(), shots.orElse(g.shots()),
			reloadTicks.orElse(g.reloadTicks()), interval.orElse(g.fireIntervalTicks()),
			goodRange.orElse(g.goodRange()), g.speed(), g.gravity(), spreadAimed.orElse(g.spreadAimed()),
			g.spreadHip(), g.recoil(), g.push(), g.ammunition(), g.slots(), g.handling()));
		return new WeaponType(weapon.id(), weapon.weaponClass(), newDamage, newInterval, newReach, newHits,
			newGun, weapon.blast(), weapon.ammunition(), weapon.ammunitionPerShot(), weapon.aim(), weapon.zones());
	}

	public Optional<WeaponChange> withField(String field, double value) {
		if (!Double.isFinite(value)) {
			return Optional.empty();
		}
		return switch (field) {
			case "damage" -> value > 0
				? Optional.of(new WeaponChange(OptionalDouble.of(value), interval, reach, shots, reloadTicks, goodRange, spreadAimed))
				: Optional.empty();
			case "interval" -> value >= 1
				? Optional.of(new WeaponChange(damage, OptionalInt.of((int) Math.round(value)), reach, shots, reloadTicks, goodRange, spreadAimed))
				: Optional.empty();
			case "reach" -> value > 0
				? Optional.of(new WeaponChange(damage, interval, OptionalDouble.of(value), shots, reloadTicks, goodRange, spreadAimed))
				: Optional.empty();
			case "shots" -> value >= 1
				? Optional.of(new WeaponChange(damage, interval, reach, OptionalInt.of((int) Math.round(value)), reloadTicks, goodRange, spreadAimed))
				: Optional.empty();
			case "reload_ticks" -> value >= 0
				? Optional.of(new WeaponChange(damage, interval, reach, shots, OptionalInt.of((int) Math.round(value)), goodRange, spreadAimed))
				: Optional.empty();
			case "good_range" -> value > 0
				? Optional.of(new WeaponChange(damage, interval, reach, shots, reloadTicks, OptionalDouble.of(value), spreadAimed))
				: Optional.empty();
			case "spread_aimed" -> value >= 0
				? Optional.of(new WeaponChange(damage, interval, reach, shots, reloadTicks, goodRange, OptionalDouble.of(value)))
				: Optional.empty();
			default -> Optional.empty();
		};
	}
}
