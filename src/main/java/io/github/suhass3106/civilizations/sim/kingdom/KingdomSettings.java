package io.github.suhass3106.civilizations.sim.kingdom;

public record KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays,
		int startResourceLands, NpcResourceLand npcOwnsResourceLand,
		int friendlyThreshold, int warnedThreshold, int hostileThreshold, int finePerPoint, int raidReputation,
		int flagPerSlotKing, int flagPerSlotKingless) {
	public KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays) {
		this(activationDistance, bodyLimit, lostProfessionDays, 2, NpcResourceLand.AUTO, 100, -30, -60, 2, 100, 16, 64);
	}

	public static KingdomSettings defaults() {
		return new KingdomSettings(4000, 80, 3, 2, NpcResourceLand.AUTO, 100, -30, -60, 2, 100, 16, 64);
	}
}
