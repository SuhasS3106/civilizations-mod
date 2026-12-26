package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;

public final class DebugCraft {
	private DebugCraft() {
	}

	public static Craft give(CivWorldState state, UnitType unit, Kingdom kingdom, CraftMotion place) {
		Craft craft = new Craft(state.military.newId(), unit.id(), unit.id(), kingdom.id, place);
		unit.parts().keySet().forEach(part -> craft.partHealth.put(part, 1.0));
		craft.fuel = unit.supply().tank();
		craft.heavyAmmunition = (int) unit.supply().ammunitionPerDay();
		craft.lightAmmunition = unit.ai().parameters().getOrDefault(CraftStones.LIGHT_ROUNDS, 0.0).intValue();
		state.military.crafts.add(craft);
		return craft;
	}
}
