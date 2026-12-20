package io.github.suhass3106.civilizations.sim.world;

public record GreenerySettings(boolean enabled, double treeDensity, double bushDensity, double flowerDensity,
		int treeClearance) {
	public static final GreenerySettings DEFAULT = new GreenerySettings(true, 1.0, 1.0, 1.0, 2);

	public GreenerySettings {
		treeDensity = Math.clamp(treeDensity, 0.0, 3.0);
		bushDensity = Math.clamp(bushDensity, 0.0, 3.0);
		flowerDensity = Math.clamp(flowerDensity, 0.0, 3.0);
		treeClearance = Math.clamp(treeClearance, 1, 5);
	}
}
