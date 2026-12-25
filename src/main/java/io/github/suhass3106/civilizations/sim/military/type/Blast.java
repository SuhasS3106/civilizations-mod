package io.github.suhass3106.civilizations.sim.military.type;

public record Blast(double power, double blockRadius, int maxBlocks, double siegeDamage) {
	public static final double SIEGE_DAMAGE_OF_ONE_POWER = 10;

	public Blast(double power, double blockRadius, int maxBlocks) {
		this(power, blockRadius, maxBlocks, power * SIEGE_DAMAGE_OF_ONE_POWER);
	}
}
