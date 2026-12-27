package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import java.util.List;
import java.util.Optional;

public final class Repairs {
	public enum Result {
		STARTED, NOT_DAMAGED, ALREADY_REPAIRING, UNDER_SIEGE, MISSING_GOODS
	}

	private Repairs() {
	}

	public static Result start(CivWorldState state, Village village, StructureId id, List<Cost> price) {
		StructureDamage damage = state.military.records.siegeDamage.structures.get(id);
		if (damage == null || id.villageId() != village.id) {
			return Result.NOT_DAMAGED;
		}
		if (damage.repairing()) {
			return Result.ALREADY_REPAIRING;
		}
		if (Sieges.isClosed(state, village.id)) {
			return Result.UNDER_SIEGE;
		}
		Optional<Village> payer = Claims.payer(state, village);
		if (payer.isEmpty() || !Cost.payAll(price, payer.get())) {
			return Result.MISSING_GOODS;
		}
		state.military.records.siegeDamage.structures.put(id, damage.withRepairing(true));
		return Result.STARTED;
	}
}
