package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class CraftFuel {
	public static final double SPEED_WITHOUT_FUEL = 0.25;
	private static final double LONGEST_WAY = 2;
	private static final double BOOSTER_USE = 4;

	private CraftFuel() {
	}

	public static boolean isEmpty(UnitType type, Craft craft) {
		return type.supply().usesFuel() && craft.fuel <= 0;
	}

	public static double speedFactor(UnitType type, Craft craft) {
		return CraftParts.speedFactor(craft) * (isEmpty(type, craft) ? SPEED_WITHOUT_FUEL : 1);
	}

	public static double range(UnitType type, Craft craft) {
		return type.supply().usesFuel() ? craft.fuel / type.supply().fuelPerBlock() : Double.MAX_VALUE;
	}

	public static void load(UnitType type, Craft craft, Stockpile stock) {
		int missing = (int) Math.floor(type.supply().tank() - craft.fuel);
		if (type.supply().usesFuel() && missing > 0) {
			craft.fuel += stock.remove(type.supply().fuel(), missing);
		}
	}

	static void burn(UnitType type, Craft craft, long ticks) {
		Vec3d place = craft.motion.position();
		if (craft.burnedAt != null && type.supply().usesFuel()) {
			double way = Math.min(place.subtract(craft.burnedAt).horizontalLength(),
				type.movement().speed() * ticks * LONGEST_WAY);
			double paid = way + craft.boostedWay * (BOOSTER_USE - 1);
			craft.fuel = Math.max(0, craft.fuel - paid * type.supply().fuelPerBlock());
		}
		craft.boostedWay = 0;
		craft.burnedAt = place;
	}
}
