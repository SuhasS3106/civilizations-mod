package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.KingAi;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;

final class KingdomChecks {
	private static final int KINGDOMS = 5;
	private static final int DAYS = 365;
	private static final int CITIZENS = 12;
	private static final int SPACING = 1000;
	private static final double MIN_MEAN_APPROVAL = 35;

	private KingdomChecks() {
	}

	static void register() {
		WorldgenCheck.register("kingdomSurvivesAYear", KingdomChecks::survivesAYear);
	}

	private static void survivesAYear(CheckContext context) {
		CivWorldState state = new CivWorldState();
		for (int i = 1; i <= KINGDOMS; i++) {
			Kingdom kingdom = Kingdoms.create(state, "Kingdom " + i, 0);
			Village village = new Village(Kingdoms.nextVillageId(state), "Town " + i,
				new Pos(i * SPACING, 64, 0), i);
			for (int c = 0; c < CITIZENS; c++) {
				village.citizens.add(new Citizen(c + 1, "c" + c, false, false));
			}
			state.villages.add(village);
			Kingdoms.addVillage(state, kingdom, village);
		}
		new Simulation(SimConfig.defaults()).advance(state, (long) DAYS * Simulation.DAY_TICKS);
		double approvalSum = 0;
		int villages = 0;
		for (Kingdom kingdom : state.kingdoms) {
			if (kingdom.villageIds.size() > KingAi.FLAG_MAX_SETTLEMENTS) {
				context.fail("kingdom " + kingdom.id + " has " + kingdom.villageIds.size() + " settlements");
			}
			for (int id : kingdom.villageIds) {
				Village village = state.villages.stream().filter(v -> v.id == id).findFirst().orElseThrow();
				if (village.citizens.isEmpty()) {
					context.fail("settlement " + village.name + " is empty");
				}
				if (village.treasury.balance() < 0) {
					context.fail("settlement " + village.name + " has a negative treasury");
				}
				approvalSum += village.approval.value();
				villages++;
			}
		}
		double meanApproval = villages == 0 ? 0 : approvalSum / villages;
		context.note("mean approval after " + DAYS + " days: " + Math.round(meanApproval));
		if (meanApproval <= MIN_MEAN_APPROVAL) {
			context.fail("mean approval " + Math.round(meanApproval) + " is not above " + MIN_MEAN_APPROVAL);
		}
	}
}
