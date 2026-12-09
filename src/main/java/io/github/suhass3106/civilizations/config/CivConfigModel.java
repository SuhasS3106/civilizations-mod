package io.github.suhass3106.civilizations.config;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.wispforest.owo.config.annotation.Config;
import io.wispforest.owo.config.annotation.Nest;

@Config(name = "civilizations", wrapperName = "CivConfig")
public class CivConfigModel {
	public long taxBase = 2;
	public double employedMultiplier = 1.5;
	public long wagePerEmployed = 1;
	public long upkeepPerBuilding = 1;
	public long foodPerFarmerField = 6;
	public long foodPerCitizen = 2;
	public double labourPerBuilderStep = 1.0;
	public double strikeThreshold = 40;
	public double emigrationThreshold = 20;
	public double strikeFraction = 0.25;
	public double approvalDriftPerStep = 0.05;

	@Nest
	public ApprovalWeights approvalWeights = new ApprovalWeights();

	public int eventDecayDays = 5;
	public double demolitionRefund = 0.25;
	public long emeraldRate = 5;
	public long coronationGrant = 100;
	public int reputationThreshold = 100;
	public int reputationDecayDays = 10;
	public long stockpileBaseCapacity = 256;
	public int catchUpBlocksPerTick = 64;
	public long tradeLevyPerTrader = 3;
	public int initialBuildRadius = 32;

	@Nest
	public Reputation reputation = new Reputation();

	public int discoveryRadius = 32;
	public int withdrawStack = 64;

	public static class ApprovalWeights {
		public double food = 25;
		public double beds = 20;
		public double employment = 20;
		public double tax = 25;
		public double events = 10;
	}

	public static class Reputation {
		public int trade = 2;
		public int golemRepair = 5;
		public int surfaceMobKill = 3;
		public int hurtVillager = -10;
		public int killVillager = -50;
		public int killGolem = -30;
		public int takeFromContainer = -5;
	}

	public SimConfig toSimConfig() {
		return new SimConfig(
			taxBase,
			employedMultiplier,
			wagePerEmployed,
			upkeepPerBuilding,
			foodPerFarmerField,
			foodPerCitizen,
			labourPerBuilderStep,
			strikeThreshold,
			emigrationThreshold,
			strikeFraction,
			approvalDriftPerStep,
			new SimConfig.ApprovalWeights(
				approvalWeights.food,
				approvalWeights.beds,
				approvalWeights.employment,
				approvalWeights.tax,
				approvalWeights.events
			),
			eventDecayDays,
			demolitionRefund,
			emeraldRate,
			coronationGrant,
			reputationThreshold,
			reputationDecayDays,
			stockpileBaseCapacity,
			catchUpBlocksPerTick,
			tradeLevyPerTrader,
			initialBuildRadius
		);
	}

	public int reputationAmount(ReputationEvent event) {
		return switch (event) {
			case TRADE -> reputation.trade;
			case GOLEM_REPAIR -> reputation.golemRepair;
			case SURFACE_MOB_KILL -> reputation.surfaceMobKill;
			case HURT_VILLAGER -> reputation.hurtVillager;
			case KILL_VILLAGER -> reputation.killVillager;
			case KILL_GOLEM -> reputation.killGolem;
			case TAKE_FROM_CONTAINER -> reputation.takeFromContainer;
		};
	}
}
