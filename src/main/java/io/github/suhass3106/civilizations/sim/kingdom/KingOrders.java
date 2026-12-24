package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import java.util.Comparator;
import java.util.Optional;

public final class KingOrders {
	private KingOrders() {
	}

	public static void daily(CivWorldState state, long day, SimConfig config, KingdomSettings settings) {
		state.kingdoms.stream()
			.sorted(Comparator.comparingInt(k -> k.id))
			.filter(k -> !k.playerRuled())
			.forEach(k -> {
				Optional<Pos> spot = Villages.byId(state, k.capitalId).map(KingOrders::flagSpot);
				KingAi.decide(state, k, new KingView(spot, config), day)
					.forEach(order -> apply(state, k, order, day, settings));
			});
	}

	private static Pos flagSpot(Village capital) {
		return new Pos(capital.centre.x() + Flags.MIN_DISTANCE + 1, capital.centre.y(), capital.centre.z());
	}

	private static void apply(CivWorldState state, Kingdom kingdom, KingOrder order, long day,
			KingdomSettings settings) {
		if (order instanceof KingOrder.SetTax tax) {
			Villages.byId(state, tax.villageId()).ifPresent(v -> v.taxRate = tax.rate());
		} else if (order instanceof KingOrder.SetTargets work) {
			Villages.byId(state, work.villageId()).ifPresent(v -> {
				v.jobTargets.putAll(work.targets());
				JobAssigner.assign(v);
			});
		} else if (order instanceof KingOrder.PlantFlag flag) {
			plantFlag(state, kingdom, flag, day, settings);
		}
	}

	private static void plantFlag(CivWorldState state, Kingdom kingdom, KingOrder.PlantFlag flag, long day,
			KingdomSettings settings) {
		int perSlot = settings.flagPerSlotKing();
		Flags.PlantOrder order = new Flags.PlantOrder(null, kingdom.id, flag.pos(), flag.sourceVillageId(), perSlot, day);
		if (Flags.plant(state, order) instanceof FlagResult.Planted) {
			Villages.byId(state, flag.sourceVillageId()).ifPresent(v -> v.treasury.withdraw(perSlot * 10L));
			kingdom.lastFlagDay = day;
		}
	}
}
