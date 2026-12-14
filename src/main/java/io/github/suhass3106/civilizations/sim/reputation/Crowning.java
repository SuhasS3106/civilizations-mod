package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;

public final class Crowning {
	public static final String FIRST_MILESTONE = "build the town hall";

	private Crowning() {
	}

	public static Kingdom crown(CivWorldState state, Village village, PlayerRef player, List<Citizen> converted,
			SimConfig config) {
		if (village.status == Village.Status.RULED) {
			throw new IllegalStateException("village " + village.id + " is already ruled");
		}
		if (!Reputation.eligible(village, player, config)) {
			throw new IllegalStateException("player is not eligible for the crown of village " + village.id);
		}
		if (state.kingdoms.stream().anyMatch(k -> k.rulers.contains(player))) {
			throw new IllegalStateException("player already rules a kingdom");
		}

		int kingdomId = state.kingdoms.stream().mapToInt(k -> k.id).max().orElse(0) + 1;
		Kingdom kingdom = new Kingdom(kingdomId);
		kingdom.rulers.add(player);
		state.kingdoms.add(kingdom);
		join(kingdom, village, converted, config);
		village.log(FIRST_MILESTONE);
		return kingdom;
	}

	public static Kingdom annex(CivWorldState state, Village village, PlayerRef player, List<Citizen> converted,
			SimConfig config) {
		if (village.status == Village.Status.RULED) {
			throw new IllegalStateException(village.name + " is already ruled");
		}
		Kingdom kingdom = state.kingdoms.stream().filter(k -> k.rulers.contains(player)).findFirst()
			.orElseThrow(() -> new IllegalStateException("you rule no kingdom: crown a village first"));
		join(kingdom, village, converted, config);
		return kingdom;
	}

	private static void join(Kingdom kingdom, Village village, List<Citizen> converted, SimConfig config) {
		kingdom.villageIds.add(village.id);
		village.status = Village.Status.RULED;
		village.buildRadius = config.initialBuildRadius();
		village.autoGrowth = true;
		village.citizens.addAll(converted);
		for (Citizen c : converted) {
			if (c.livingAdult() && c.job != Job.IDLE) {
				village.jobTargets.merge(c.job, 1, Integer::sum);
			}
			village.nextId = Math.max(village.nextId, c.id + 1);
		}
		village.stockpile.setCapacity(config.stockpileBaseCapacity());
		village.treasury.deposit(config.coronationGrant());
	}
}
