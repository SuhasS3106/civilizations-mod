package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;

public record KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays,
		int friendlyThreshold, int warnedThreshold, int hostileThreshold, int finePerPoint, int raidReputation,
		int flagPerSlotKing, int flagPerSlotKingless, int lineGapDays, int goodsWaitDays, double trackWaitShare,
		int proposalRelation, long trainLocomotivePrice, long trainCarPrice) {
	public KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays,
			int friendlyThreshold, int warnedThreshold, int hostileThreshold, int finePerPoint, int raidReputation,
			int flagPerSlotKing, int flagPerSlotKingless) {
		this(activationDistance, bodyLimit, lostProfessionDays, friendlyThreshold, warnedThreshold, hostileThreshold,
			finePerPoint, raidReputation, flagPerSlotKing, flagPerSlotKingless, 10, 3, 0.25, 30,
			TrainDispatch.LOCOMOTIVE_PRICE, TrainDispatch.CAR_PRICE);
	}

	public KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays) {
		this(activationDistance, bodyLimit, lostProfessionDays, 100, -30, -60, 2, 100, 16, 64);
	}

	public static KingdomSettings defaults() {
		return new KingdomSettings(4000, 80, 3, 100, -30, -60, 2, 100, 16, 64);
	}
}
