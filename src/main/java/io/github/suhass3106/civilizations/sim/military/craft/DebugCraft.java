package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.Optional;

public final class DebugCraft {
	private static final double STANDS_STILL = 0.01;

	private DebugCraft() {
	}

	public static Craft give(CivWorldState state, UnitType unit, Optional<Kingdom> kingdom, CraftMotion place) {
		Craft craft = new Craft(state.military.newId(), unit.id(), unit.id(),
			kingdom.map(owner -> owner.id).orElse(Craft.NO_KINGDOM), place);
		unit.parts().keySet().forEach(part -> craft.partHealth.put(part, 1.0));
		supply(unit, craft);
		state.military.crafts.add(craft);
		return craft;
	}

	static void supplyWhenParked(UnitType unit, Craft craft) {
		if (craft.isForEverybody() && Math.abs(craft.motion.speed()) < STANDS_STILL) {
			supply(unit, craft);
		}
	}

	private static void supply(UnitType unit, Craft craft) {
		craft.fuel = unit.supply().tank();
		craft.heavyAmmunition = (int) unit.supply().ammunitionPerDay();
		craft.lightAmmunition = unit.ai().parameters().getOrDefault(CraftStones.LIGHT_ROUNDS, 0.0).intValue();
	}
}
