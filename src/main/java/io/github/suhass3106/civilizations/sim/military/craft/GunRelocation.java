package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public final class GunRelocation {
	public static final double SHIFT_DISTANCE = 14;
	public static final long COOLDOWN_TICKS = 200;
	private static final String MOVING_ACCURACY = "moving_accuracy";
	private static final double DEFAULT_MOVING_ACCURACY = 0.45;
	private static final double MOVING_SPEED = 0.02;

	private GunRelocation() {
	}

	public static boolean isMobileGun(Craft craft, UnitType type) {
		if (craft.isAPost() || craft.steered || !CraftParts.canMove(craft)) {
			return false;
		}
		String family = type.family();
		return (family.equals("catapult") || family.equals("artillery")) && type.movement().speed() > 0;
	}

	public static boolean onHit(CivWorldState state, Craft craft, UnitType type, Vec3d attacker, long tick) {
		if (!isMobileGun(craft, type)) {
			return false;
		}
		Optional<Squad> squad = Crew.driver(craft, type).flatMap(id -> Armies.squadOf(state, id));
		if (squad.isEmpty()) {
			return false;
		}
		Squad unit = squad.get();
		if (unit.order.type().equals(Order.RETREAT) || tick - unit.order.tick() < COOLDOWN_TICKS) {
			return false;
		}
		Vec3d here = craft.motion.position();
		Vec3d fromEnemy = here.subtract(attacker);
		double length = fromEnemy.horizontalLength();
		Vec3d side = length > 0.1
			? new Vec3d(-fromEnemy.z() / length, 0, fromEnemy.x() / length)
			: new Vec3d(1, 0, 0);
		double sign = (craft.id % 2 == 0) ? 1 : -1;
		Vec3d destination = here.add(side.scale(SHIFT_DISTANCE * sign));
		unit.order = Order.of(Order.HOLD, new OrderTarget.Place(destination), unit.order.giver(), tick);
		return true;
	}

	public static double movingSpreadFactor(Craft craft, UnitType type) {
		if (craft.motion.speed() <= MOVING_SPEED) {
			return 1.0;
		}
		double accuracy = type.ai().parameters().getOrDefault(MOVING_ACCURACY, DEFAULT_MOVING_ACCURACY);
		return 1.0 / Math.max(0.25, accuracy);
	}
}
