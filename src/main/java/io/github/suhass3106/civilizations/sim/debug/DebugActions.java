package io.github.suhass3106.civilizations.sim.debug;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Crowning;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;

public final class DebugActions {
	private DebugActions() {
	}

	public static void setReputation(Village village, PlayerRef player, int amount, long day) {
		village.reputation.put(player, amount);
		village.lastContact.put(player, day);
	}

	public static void addReputation(Village village, PlayerRef player, int amount, long day) {
		Reputation.apply(village, player, amount, day);
	}

	public static void crown(CivWorldState state, Village village, PlayerRef player, SimConfig config) {
		Kingdom kingdom = Kingdoms.of(state, village.id)
			.orElseThrow(() -> new IllegalStateException(village.name + " has no kingdom"));
		Integer previous = village.reputation.get(player);
		village.reputation.put(player, Math.max(previous == null ? 0 : previous, config.reputationThreshold()));
		try {
			Crowning.crown(state, kingdom, player, config);
		} catch (IllegalStateException refused) {
			if (previous == null) {
				village.reputation.remove(player);
			} else {
				village.reputation.put(player, previous);
			}
			throw refused;
		}
	}

	public static void addTreasury(Village village, long coins) {
		if (coins < 0) {
			throw new IllegalArgumentException("negative coins: " + coins);
		}
		village.treasury.deposit(coins);
	}

	public static Citizen spawnCitizen(Village village, Job jobOrNull, NameGenerator names) {
		int id = village.newId();
		Citizen citizen = new Citizen(id, names.forCitizen(id), false, false);
		citizen.jobOverride = jobOrNull;
		village.citizens.add(citizen);
		JobAssigner.assign(village);
		return citizen;
	}

	public static void setApproval(Village village, double value) {
		village.approval.set(value);
	}
}
