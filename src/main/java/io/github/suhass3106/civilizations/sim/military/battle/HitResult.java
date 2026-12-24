package io.github.suhass3106.civilizations.sim.military.battle;

public record HitResult(double healthLost, boolean blocked, boolean stoppedByProtection, double lastDamage,
		int protectionTicks) {
}
