package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class KingAi {
	public static final double TAX_LOW = 0.75;
	public static final double TAX_NORMAL = 1.0;
	public static final double TAX_HIGH = 1.25;
	public static final double LOW_APPROVAL = 45;
	public static final double HIGH_APPROVAL = 70;
	public static final long TAX_HIGH_MAX_TREASURY = 100;
	public static final long FLAG_TREASURY = 800;
	public static final int FLAG_MAX_SETTLEMENTS = 8;
	public static final long FLAG_GAP_DAYS = 40;

	private KingAi() {
	}

	public static List<KingOrder> decide(CivWorldState state, Kingdom kingdom, KingView view, long day) {
		Optional<Village> capital = Villages.byId(state, kingdom.capitalId);
		if (capital.isEmpty()) {
			return List.of();
		}
		List<KingOrder> orders = new ArrayList<>();
		for (int id : kingdom.villageIds) {
			Villages.byId(state, id).ifPresent(v -> orders.add(new KingOrder.SetTax(v.id, tax(v))));
		}
		if (canPlantFlag(kingdom, capital.get(), day) && view.flagSpot().isPresent()) {
			orders.add(new KingOrder.PlantFlag(capital.get().id, view.flagSpot().get()));
		}
		return orders;
	}

	static double tax(Village village) {
		double approval = village.approval.value();
		if (approval < LOW_APPROVAL) {
			return TAX_LOW;
		}
		if (approval > HIGH_APPROVAL && village.treasury.balance() < TAX_HIGH_MAX_TREASURY) {
			return TAX_HIGH;
		}
		return TAX_NORMAL;
	}

	static boolean canPlantFlag(Kingdom kingdom, Village capital, long day) {
		return kingdom.villageIds.size() < FLAG_MAX_SETTLEMENTS
			&& capital.treasury.balance() > FLAG_TREASURY
			&& day - kingdom.lastFlagDay >= FLAG_GAP_DAYS;
	}
}
