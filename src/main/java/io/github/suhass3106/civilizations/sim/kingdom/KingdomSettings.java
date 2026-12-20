package io.github.suhass3106.civilizations.sim.kingdom;

public record KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays,
		int startResourceLands, NpcResourceLand npcOwnsResourceLand) {
	public KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays) {
		this(activationDistance, bodyLimit, lostProfessionDays, 2, NpcResourceLand.AUTO);
	}

	public static KingdomSettings defaults() {
		return new KingdomSettings(4000, 80, 3, 2, NpcResourceLand.AUTO);
	}
}
