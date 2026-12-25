package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.List;

public final class PowderLoss {
	private PowderLoss() {
	}

	public static boolean isBurnedStore(StructureDamage damage) {
		return damage.stage() == Stage.RUIN && damage.shown() != Stage.RUIN
			&& damage.stopped().filter(Effects::storesPowder).isPresent();
	}

	public static long burn(Village village) {
		return village.stockpile.remove(Goods.POWDER, village.stockpile.count(Goods.POWDER));
	}

	static void daily(CivWorldState state) {
		List.copyOf(state.military.records.siegeDamage.structures.values()).stream()
			.filter(PowderLoss::isBurnedStore)
			.forEach(damage -> Villages.byId(state, damage.id().villageId()).ifPresent(PowderLoss::burn));
	}
}
