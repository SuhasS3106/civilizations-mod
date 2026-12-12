package io.github.suhass3106.civilizations.sim;

public record SimConfig(
	long taxBase,
	double employedMultiplier,
	long wagePerEmployed,
	long upkeepPerBuilding,
	long foodPerCitizen,
	double labourPerBuilderStep,
	double strikeThreshold,
	double emigrationThreshold,
	double strikeFraction,
	double approvalDriftPerStep,
	ApprovalWeights approvalWeights,
	int eventDecayDays,
	double demolitionRefund,
	long emeraldRate,
	long coronationGrant,
	int reputationThreshold,
	int reputationDecayDays,
	int reputationDecayPerDay,
	long stockpileBaseCapacity,
	int catchUpBlocksPerTick,
	long tradeLevyPerTrader,
	int initialBuildRadius,
	long demolitionCoins,
	double demolitionApprovalDrop,
	double demolitionApprovalEvent,
	int childGrowthDays,
	double raidDefendedApproval,
	double moodHappyThreshold,
	double moodHomelessPenalty,
	double moodIdlePenalty,
	double moodHungryPenalty
) {
	public record ApprovalWeights(double food, double beds, double employment, double tax, double events) {
	}

	public static SimConfig defaults() {
		return new SimConfig(
			2,
			1.5,
			1,
			1,
			2,
			1.0,
			40,
			20,
			0.25,
			0.05,
			new ApprovalWeights(25, 20, 20, 25, 10),
			5,
			0.25,
			5,
			100,
			100,
			10,
			10,
			256,
			64,
			3,
			32,
			10,
			5,
			-10,
			1,
			15,
			60,
			15,
			10,
			15
		);
	}
}
