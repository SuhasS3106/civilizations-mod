package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.battle.Hit;
import io.github.suhass3106.civilizations.sim.military.battle.HitResult;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult.Outcome;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Part;
import java.util.Comparator;
import java.util.Map;

public final class CraftParts {
	public static final String BODY = "body";
	public static final String ENGINE = "engine";
	public static final String WEAPON = "weapon";
	public static final String FRONT = "front";
	private static final double SPEED_IN_THE_WORST_CONDITION = 0.5;

	private CraftParts() {
	}

	public static PartResult hit(Craft craft, UnitType type, String part, String side, double damage) {
		Part target = type.parts().get(part);
		if (target == null || damage <= target.thresholdOn(side) || health(craft, part) <= 0) {
			return PartResult.NOTHING;
		}
		PartShield shield = craft.partShields.getOrDefault(part, PartShield.NONE);
		HitResult result = HitRules.apply(new Hit(damage, true, 0), armourOf(target), shield.lastDamage(),
			shield.ticks(), false);
		craft.partShields.put(part, new PartShield(result.lastDamage(), result.protectionTicks()));
		if (result.healthLost() <= 0) {
			return new PartResult(Outcome.PROTECTED, 0);
		}
		double left = Math.max(0, health(craft, part) - result.healthLost() / target.health());
		craft.partHealth.put(part, left);
		return new PartResult(left > 0 ? Outcome.DAMAGED : broken(craft, type, part), result.healthLost());
	}

	private static Outcome broken(Craft craft, UnitType type, String part) {
		if (part.equals(ENGINE)) {
			stop(craft);
		}
		return part.equals(body(type)) ? Outcome.DESTROYED : Outcome.BROKEN;
	}

	private static CombatValues armourOf(Part part) {
		return new CombatValues(part.health(), 0, 0, 0, "", part.armour(), 0, 0, 0, 0, false);
	}

	public static void rest(Craft craft, int ticks) {
		craft.partShields.replaceAll((part, shield) -> shield.after(ticks));
	}

	public static double health(Craft craft, String part) {
		return craft.partHealth.getOrDefault(part, 1.0);
	}

	public static String body(UnitType type) {
		if (type.parts().containsKey(BODY)) {
			return BODY;
		}
		return type.parts().entrySet().stream()
			.sorted(Map.Entry.comparingByKey())
			.max(Comparator.comparingDouble(part -> part.getValue().health()))
			.map(Map.Entry::getKey)
			.orElse(BODY);
	}

	public static boolean canMove(Craft craft) {
		return health(craft, ENGINE) > 0;
	}

	public static double speedFactor(Craft craft) {
		return canMove(craft)
			? SPEED_IN_THE_WORST_CONDITION + (1 - SPEED_IN_THE_WORST_CONDITION) * craft.care.condition() : 0;
	}

	public static void stop(Craft craft) {
		CraftMotion motion = craft.motion;
		craft.motion = new CraftMotion(motion.position(), motion.yaw(), motion.pitch(), motion.roll(), 0);
	}
}
