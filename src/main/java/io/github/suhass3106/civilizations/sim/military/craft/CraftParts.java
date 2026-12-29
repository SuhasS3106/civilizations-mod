package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.battle.Hit;
import io.github.suhass3106.civilizations.sim.military.battle.HitResult;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult.Outcome;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Part;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.Map;

public final class CraftParts {
	public static final String BODY = "body";
	public static final String ENGINE = "engine";
	public static final String WEAPON = "weapon";
	public static final String FRONT = "front";
	public static final String REAR = "rear";
	private static final double LEAST_BULLET_SHARE = 0.25;
	private static final double FROM_BEHIND = 0.5;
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
		return lose(craft, type, part, result.healthLost());
	}

	public static PartResult bullet(Craft craft, UnitType type, String side, double damage) {
		String part = body(type);
		Part target = type.parts().get(part);
		if (target == null || damage <= 0 || health(craft, part) <= 0) {
			return PartResult.NOTHING;
		}
		double threshold = target.thresholdOn(side);
		double share = threshold <= damage ? 1 : Math.max(LEAST_BULLET_SHARE, damage / threshold);
		return lose(craft, type, part, HitRules.afterArmour(damage * share, armourOf(target)));
	}

	public static PartResult ram(Craft craft, UnitType type, double share) {
		String part = body(type);
		if (!type.parts().containsKey(part) || share <= 0 || health(craft, part) <= 0) {
			return PartResult.NOTHING;
		}
		return lose(craft, type, part, share * type.parts().get(part).health());
	}

	public static String sideHit(double yaw, Vec3d way) {
		Vec3d ahead = new DeckSpot(1, 0).world(Vec3d.ZERO, yaw, 0);
		return way.length() > 0 && way.normalize().dot(ahead) > FROM_BEHIND ? REAR : FRONT;
	}

	private static PartResult lose(Craft craft, UnitType type, String part, double lost) {
		double left = Math.max(0, health(craft, part) - lost / type.parts().get(part).health());
		craft.partHealth.put(part, left);
		return new PartResult(left > 0 ? Outcome.DAMAGED : broken(craft, type, part), lost);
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
