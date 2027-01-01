package io.github.suhass3106.civilizations.config;

import io.wispforest.owo.config.annotation.Config;
import io.wispforest.owo.config.annotation.Nest;
import io.wispforest.owo.config.annotation.RangeConstraint;
import java.util.List;

@Config(name = "civilizations", wrapperName = "CivConfig")
public class CivConfigModel {
	@RangeConstraint(min = 0, max = 1000000)
	public long taxBase = 2;
	@RangeConstraint(min = 0, max = 100)
	public double employedMultiplier = 1.5;
	@RangeConstraint(min = 0, max = 1000000)
	public long wagePerEmployed = 1;
	@RangeConstraint(min = 0, max = 1000000)
	public long upkeepPerBuilding = 1;
	@RangeConstraint(min = 0, max = 1000000)
	public long foodPerCitizen = 2;
	@RangeConstraint(min = 0.001, max = 1000)
	public double labourPerBuilderStep = 1.0;
	@RangeConstraint(min = 0, max = 100)
	public double strikeThreshold = 40;
	@RangeConstraint(min = 0, max = 100)
	public double emigrationThreshold = 20;
	@RangeConstraint(min = 0, max = 1)
	public double strikeFraction = 0.25;
	@RangeConstraint(min = 0, max = 100)
	public double approvalDriftPerStep = 0.05;

	@Nest
	public ApprovalWeights approvalWeights = new ApprovalWeights();

	@RangeConstraint(min = 1, max = 365)
	public int eventDecayDays = 5;
	@RangeConstraint(min = 0, max = 1)
	public double demolitionRefund = 0.25;
	@RangeConstraint(min = 0, max = 1000000)
	public long emeraldRate = 5;
	@RangeConstraint(min = 0, max = 1000000000)
	public long coronationGrant = 100;
	public int reputationThreshold = 100;
	@RangeConstraint(min = 0, max = 3650)
	public int reputationDecayDays = 10;
	@RangeConstraint(min = 0, max = 1000000)
	public int reputationDecayPerDay = 10;
	@RangeConstraint(min = 0, max = 1000000000)
	public long stockpileBaseCapacity = 256;
	@RangeConstraint(min = 1, max = 100000)
	public int catchUpBlocksPerTick = 64;
	@RangeConstraint(min = 0, max = 1000000)
	public long tradeLevyPerTrader = 3;
	@RangeConstraint(min = 1, max = 512)
	public int initialBuildRadius = 64;
	@RangeConstraint(min = 0, max = 1000000)
	public long demolitionCoins = 10;
	@RangeConstraint(min = 0, max = 100)
	public double demolitionApprovalDrop = 5;
	@RangeConstraint(min = -100, max = 100)
	public double demolitionApprovalEvent = -10;
	@RangeConstraint(min = 0, max = 365)
	public int childGrowthDays = 1;
	@RangeConstraint(min = -100, max = 100)
	public double raidDefendedApproval = 15;
	@RangeConstraint(min = 0, max = 100)
	public double moodHappyThreshold = 60;
	@RangeConstraint(min = 0, max = 100)
	public double moodHomelessPenalty = 15;
	@RangeConstraint(min = 0, max = 100)
	public double moodIdlePenalty = 10;
	@RangeConstraint(min = 0, max = 100)
	public double moodHungryPenalty = 15;
	@RangeConstraint(min = 0, max = 1000)
	public int growthFreeBeds = 2;
	@RangeConstraint(min = 0, max = 1)
	public double growthStorageFraction = 0.9;
	@RangeConstraint(min = 0, max = 365)
	public int growthFoodBufferDays = 3;
	@RangeConstraint(min = 0, max = 1000000000)
	public long growthReserve = 50;
	@RangeConstraint(min = 1, max = 1000000)
	public int growthSiteTries = 2000;
	@RangeConstraint(min = 0, max = 100000)
	public long refineryWoodReserve = 64;
	@RangeConstraint(min = 32, max = 512)
	public int outpostStationRadius = 96;

	@RangeConstraint(min = 64, max = 100000)
	public int maxRouteLength = 4096;
	@RangeConstraint(min = 64, max = 1000)
	public int maxSidingLength = 200;
	@RangeConstraint(min = 100, max = 10000000)
	public int maxSearchNodes = 200000;
	@RangeConstraint(min = 0, max = 1000000)
	public long coinsPerBlock = 2;
	@RangeConstraint(min = 0, max = 1000000)
	public long coinsPerEarthworkBlock = 1;
	@RangeConstraint(min = 0, max = 1000000)
	public long coinsPerBridgeBlock = 4;
	@RangeConstraint(min = 0, max = 1000000)
	public long trainLocomotivePrice = 200;
	public long trainCarPrice = 50;
	public long coinsPerCantileverBlock = 4;
	@RangeConstraint(min = 4, max = 256)
	public int cantileverMinLength = 16;
	@RangeConstraint(min = 0.1, max = 1000)
	public double labourPerBlock = 4.0;
	@RangeConstraint(min = 1, max = 16)
	public int buildersPerEdge = 2;
	@RangeConstraint(min = 4, max = 256)
	public int maxPierHeight = 24;
	@RangeConstraint(min = 0.1, max = 2.0)
	public double maxSpeed = 0.8;
	@RangeConstraint(min = 0.001, max = 0.1)
	public double acceleration = 0.004;
	@RangeConstraint(min = 0.001, max = 0.1)
	public double deceleration = 0.008;
	@RangeConstraint(min = 0, max = 2400)
	public int dwellTicks = 100;
	@RangeConstraint(min = 0, max = 400)
	public int bellTicks = 40;
	@RangeConstraint(min = 1, max = 256)
	public int itemsPerDwellTick = 16;
	@RangeConstraint(min = 1, max = 4096)
	public long wagonItems = 256;
	@RangeConstraint(min = 1, max = 4096)
	public long wagonFood = 64;
	@RangeConstraint(min = 1, max = 64)
	public int coachSeats = 8;
	@RangeConstraint(min = 1, max = 64)
	public int vehiclesPerWagon = 1;
	@RangeConstraint(min = 1, max = 128)
	public int troopCars = 24;
	@Nest
	public Deals deals = new Deals();

	public boolean structureAnimation = true;
	public boolean structureSound = true;

	@Nest
	public Reputation reputation = new Reputation();

	@Nest
	public Greenery greenery = new Greenery();

	@Nest
	public MilitaryComplex complex = new MilitaryComplex();

	public boolean settlementRoads = false;
	public boolean siegeBreaksOtherBlocks = true;
	public boolean vehiclesBreakBlocksInPeace = true;

	@RangeConstraint(min = 0, max = 100000)
	public int activationDistance = 4000;
	@RangeConstraint(min = 0, max = 1000)
	public int bodyLimit = 80;
	@RangeConstraint(min = 2, max = 1000)
	public int battleBodyLimit = 240;
	@RangeConstraint(min = 2, max = 2000)
	public int serverBodyLimit = 320;
	@RangeConstraint(min = 0, max = 2000)
	public int visibleSoldiers = 320;
	@RangeConstraint(min = 0, max = 365)
	public int lostProfessionDays = 3;
	@RangeConstraint(min = 0, max = 10000)
	public int friendlyThreshold = 100;
	@RangeConstraint(min = -10000, max = 0)
	public int warnedThreshold = -30;
	@RangeConstraint(min = -10000, max = 0)
	public int hostileThreshold = -60;
	@RangeConstraint(min = 0, max = 1000)
	public int finePerPoint = 2;
	@RangeConstraint(min = 0, max = 10000)
	public int raidReputation = 100;
	@RangeConstraint(min = 1, max = 64)
	public int flagPerSlotKing = 16;
	@RangeConstraint(min = 1, max = 64)
	public int flagPerSlotKingless = 64;
	@RangeConstraint(min = 1, max = 1000)
	public int lineGapDays = 10;
	@RangeConstraint(min = 1, max = 1000)
	public int goodsWaitDays = 3;
	@RangeConstraint(min = 0, max = 1)
	public double trackWaitShare = 0.25;
	@RangeConstraint(min = -100, max = 100)
	public int proposalRelation = 30;
	@RangeConstraint(min = 1, max = 100000)
	public int overlayMaxParticlesPerTick = 256;
	@RangeConstraint(min = 1, max = 64)
	public int withdrawStack = 64;
	public List<String> pathBlocks = List.of("minecraft:dirt_path", "minecraft:gravel", "minecraft:cobblestone",
		"minecraft:mossy_cobblestone", "minecraft:stone_bricks", "minecraft:smooth_sandstone");
	@RangeConstraint(min = 1, max = 512)
	public int visibleRadius = 48;
	@RangeConstraint(min = 1, max = 100000)
	public int nearCatchUpThreshold = 64;
	@RangeConstraint(min = 0, max = 100000)
	public int bodyRespawnDelayTicks = 100;
	@RangeConstraint(min = 1, max = 100000)
	public int builderGraceTicks = 300;
	@RangeConstraint(min = 1, max = 100000)
	public int catchUpGraceTicks = 10;
	@RangeConstraint(min = 1, max = 32)
	public double builderReach = 3.5;
	@RangeConstraint(min = 2, max = 32)
	public double builderEyeReach = 4.5;
	@RangeConstraint(min = 1, max = 200)
	public int swingTicks = 10;

	public static class ApprovalWeights {
		public double food = 20;
		public double beds = 15;
		public double employment = 15;
		public double tax = 20;
		public double services = 20;
		public double events = 10;
	}

	public static class Deals {
		@RangeConstraint(min = 1, max = 100)
		public int proposalDays = 3;
		@RangeConstraint(min = 0, max = 100)
		public int hostileDays = 3;
		@RangeConstraint(min = 0, max = 100)
		public int homeDays = 1;
		@RangeConstraint(min = 0, max = 100000)
		public long visitorFare = 1;
		@RangeConstraint(min = 0, max = 64)
		public int visitorsPerStop = 4;
		@RangeConstraint(min = 0, max = 100000)
		public long crossingFee = 200;
	}

	public static class MilitaryComplex {
		@RangeConstraint(min = 32, max = 256)
		public int radius = 112;
		@RangeConstraint(min = 32, max = 256)
		public int enlargedRadius = 144;
		@RangeConstraint(min = 0, max = 1000000)
		public long enlargeCoins = 1500;
		@RangeConstraint(min = 0, max = 1000000)
		public long enlargeSteel = 100;
		@RangeConstraint(min = 0, max = 100)
		public int enlargeBuildings = 3;
		@RangeConstraint(min = 0, max = 365)
		public int demandDays = 3;
		@RangeConstraint(min = 0, max = 100)
		public int movesPerDay = 4;
		@RangeConstraint(min = 0, max = 100)
		public int foodDays = 5;
		@RangeConstraint(min = 0, max = 100)
		public int maxHeightDifference = 10;
	}

	public static class Reputation {
		public int trade = 10;
		public int golemRepair = 7;
		public int surfaceMobKill = 10;
		public int hurtVillager = -10;
		public int killVillager = -50;
		public int killGolem = -30;
		public int takeFromContainer = -5;
		public int brokenBlock = -1;
	}

	public static class Greenery {
		public boolean enabled = true;
		@RangeConstraint(min = 0.0, max = 3.0)
		public double treeDensity = 1.0;
		@RangeConstraint(min = 0.0, max = 3.0)
		public double bushDensity = 1.0;
		@RangeConstraint(min = 0.0, max = 3.0)
		public double flowerDensity = 1.0;
		@RangeConstraint(min = 1, max = 5)
		public int treeClearance = 2;
	}
}
