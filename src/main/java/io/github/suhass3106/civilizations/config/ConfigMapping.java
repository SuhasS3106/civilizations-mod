package io.github.suhass3106.civilizations.config;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.construction.ExecutionSettings;
import io.github.suhass3106.civilizations.sim.kingdom.ComplexSettings;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.rail.DealSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.world.GreenerySettings;

public final class ConfigMapping {
	private ConfigMapping() {
	}

	public static SimConfig simConfig(CivConfig c) {
		return new SimConfig(
			c.taxBase(),
			c.employedMultiplier(),
			c.wagePerEmployed(),
			c.upkeepPerBuilding(),
			c.foodPerCitizen(),
			c.labourPerBuilderStep(),
			c.strikeThreshold(),
			c.emigrationThreshold(),
			c.strikeFraction(),
			c.approvalDriftPerStep(),
			new SimConfig.ApprovalWeights(
				c.approvalWeights.food(),
				c.approvalWeights.beds(),
				c.approvalWeights.employment(),
				c.approvalWeights.tax(),
				c.approvalWeights.services(),
				c.approvalWeights.events()
			),
			c.eventDecayDays(),
			c.demolitionRefund(),
			c.emeraldRate(),
			c.coronationGrant(),
			c.reputationThreshold(),
			c.reputationDecayDays(),
			c.reputationDecayPerDay(),
			c.stockpileBaseCapacity(),
			c.catchUpBlocksPerTick(),
			c.tradeLevyPerTrader(),
			c.initialBuildRadius(),
			c.demolitionCoins(),
			c.demolitionApprovalDrop(),
			c.demolitionApprovalEvent(),
			c.childGrowthDays(),
			c.raidDefendedApproval(),
			c.moodHappyThreshold(),
			c.moodHomelessPenalty(),
			c.moodIdlePenalty(),
			c.moodHungryPenalty(),
			c.growthFreeBeds(),
			c.growthStorageFraction(),
			c.growthFoodBufferDays(),
			c.growthReserve(),
			c.growthSiteTries(),
			c.refineryWoodReserve(),
			c.outpostStationRadius(),
			new ComplexSettings(
				c.militaryComplex.radius(),
				c.militaryComplex.enlargedRadius(),
				c.militaryComplex.enlargeCoins(),
				c.militaryComplex.enlargeSteel(),
				c.militaryComplex.enlargeBuildings(),
				c.militaryComplex.demandDays(),
				c.militaryComplex.movesPerDay(),
				c.militaryComplex.foodDays(),
				c.militaryComplex.maxHeightDifference()
			)
		);
	}

	public static ExecutionSettings executionSettings(CivConfig c) {
		return new ExecutionSettings(c.catchUpBlocksPerTick(), c.nearCatchUpThreshold());
	}

	public static RailSettings railSettings(CivConfig c) {
		return new RailSettings(c.maxRouteLength(), c.maxSearchNodes(), c.coinsPerBlock(), c.coinsPerEarthworkBlock(),
			c.coinsPerBridgeBlock(), c.labourPerBlock(), c.buildersPerEdge(), c.maxPierHeight(), c.maxSpeed(),
			c.acceleration(), c.deceleration(), c.dwellTicks(), c.bellTicks(), c.itemsPerDwellTick(), c.wagonItems(),
			c.wagonFood(), c.coachSeats(), c.cantileverMinLength(), c.coinsPerCantileverBlock(),
			c.maxSidingLength(), c.vehiclesPerWagon(), c.troopCars(),
			new DealSettings(c.dealProposalDays(), c.dealHostileDays(), c.dealTrainHomeDays(), c.visitorFare(),
				c.visitorsPerStop(), c.dealCrossingFee()));
	}

	public static KingdomSettings kingdomSettings(CivConfig c) {
		return new KingdomSettings(c.activationDistance(), c.bodyLimit(), c.lostProfessionDays(),
			c.friendlyThreshold(), c.warnedThreshold(), c.hostileThreshold(), c.finePerPoint(),
			c.raidReputation(), c.flagPerSlotKing(), c.flagPerSlotKingless(), c.lineGapDays(), c.goodsWaitDays(),
			c.trackWaitShare(), c.proposalRelation(), c.trainLocomotivePrice(), c.trainCarPrice());
	}

	public static ReputationAmounts reputationAmounts(CivConfig c) {
		return new ReputationAmounts(
			c.reputation.trade(),
			c.reputation.golemRepair(),
			c.reputation.surfaceMobKill(),
			c.reputation.hurtVillager(),
			c.reputation.killVillager(),
			c.reputation.killGolem(),
			c.reputation.takeFromContainer(),
			c.reputation.brokenBlock()
		);
	}

	public static GreenerySettings greenerySettings(CivConfig c) {
		return new GreenerySettings(
			c.greenery.enabled(),
			c.greenery.treeDensity(),
			c.greenery.bushDensity(),
			c.greenery.flowerDensity(),
			c.greenery.treeClearance()
		);
	}
}
