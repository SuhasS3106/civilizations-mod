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
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Crowning;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;

public final class DebugActions {
	private DebugActions() {
	}

	public static void setReputation(Kingdom kingdom, PlayerRef player, int amount, long day) {
		kingdom.reputation.put(player, amount);
		kingdom.lastContact.put(player, day);
	}

	public static void addReputation(Kingdom kingdom, PlayerRef player, int amount, long day) {
		Reputation.apply(kingdom, player, amount, day);
	}

	public static void crown(CivWorldState state, Village village, PlayerRef player, SimConfig config) {
		Kingdom kingdom = Kingdoms.of(state, village.id)
			.orElseThrow(() -> new IllegalStateException(village.name + " has no kingdom"));
		Integer previous = kingdom.reputation.get(player);
		kingdom.reputation.put(player, Math.max(previous == null ? 0 : previous, config.reputationThreshold()));
		try {
			Crowning.crown(state, kingdom, player, config);
		} catch (IllegalStateException refused) {
			if (previous == null) {
				kingdom.reputation.remove(player);
			} else {
				kingdom.reputation.put(player, previous);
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

	public static long addWood(Village village, long amount) {
		if (amount < 0) {
			throw new IllegalArgumentException("negative wood: " + amount);
		}
		return amount - village.stockpile.add(Goods.WOOD, amount);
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
