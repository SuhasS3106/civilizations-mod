package io.github.suhass3106.civilizations.sim.kingdom;

public record KingdomSettings(int activationDistance, int bodyLimit, int lostProfessionDays) {
	public static KingdomSettings defaults() {
		return new KingdomSettings(4000, 80, 3);
	}
}
