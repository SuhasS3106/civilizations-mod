package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.CombatValues;

public final class HitRules {
	public static final int PROTECTION_TICKS = 20;
	public static final int PROTECTED_ABOVE = 10;
	private static final double FULL = 20;
	private static final double SCALE = 25;
	private static final double LEAST_ARMOUR_PART = 0.2;

	private HitRules() {
	}

	public static HitResult apply(Hit hit, CombatValues target, double lastDamage, int protectionTicks,
			boolean shieldRaised) {
		boolean blocked = shieldRaised && target.shield() && hit.fromTheFront() && hit.damage() > 0;
		double damage = blocked ? 0 : Math.max(0, hit.damage());
		if (protectionTicks > PROTECTED_ABOVE) {
			return damage <= lastDamage
				? new HitResult(0, blocked, !blocked, lastDamage, protectionTicks)
				: new HitResult(afterArmour(damage - lastDamage, target), false, false, damage, protectionTicks);
		}
		return new HitResult(afterArmour(damage, target), blocked, false, damage, PROTECTION_TICKS);
	}

	public static double afterArmour(double damage, CombatValues target) {
		double armour = Math.clamp(target.armour() - damage / (2 + target.toughness() / 4),
			target.armour() * LEAST_ARMOUR_PART, FULL);
		double protection = Math.clamp(target.protection(), 0, FULL);
		return damage * (1 - armour / SCALE) * (1 - protection / SCALE);
	}
}
