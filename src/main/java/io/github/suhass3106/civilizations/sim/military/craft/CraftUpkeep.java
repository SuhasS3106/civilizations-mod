package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Upkeep;
import java.util.Optional;

public final class CraftUpkeep {
	public static final int RESERVE_PAYS_EACH_DAYS = 5;
	public static final double CONDITION_IN_A_DAY = 0.1;

	private CraftUpkeep() {
	}

	public static void daily(CivWorldState state, UnitType type, Craft craft) {
		boolean due = !craft.care.inReserve() || craft.care.reserveDays() == 0;
		if (craft.care.inReserve()) {
			craft.care = craft.care.nextReserveDay(RESERVE_PAYS_EACH_DAYS);
		}
		if (due) {
			boolean paid = pay(state, craft, type.cost().upkeep());
			craft.care = craft.care.better(paid ? CONDITION_IN_A_DAY : -CONDITION_IN_A_DAY);
		}
	}

	private static boolean pay(CivWorldState state, Craft craft, Upkeep upkeep) {
		Optional<Village> payer = CraftHome.of(state, craft).filter(village -> CraftHome.has(village, upkeep.goods()));
		if (payer.isEmpty() || !WarChest.withdraw(state, craft.kingdomId, upkeep.crowns())) {
			return false;
		}
		CraftHome.take(payer.get(), upkeep.goods());
		return true;
	}
}
