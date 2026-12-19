package io.github.suhass3106.civilizations.sim.world;

public record SettlementSite(SiteKey key, boolean capital, int x, int z, int surfaceY, String biome, long seed) {
	public GroundPad pad() {
		int half = capital ? SettlementPlanner.HALF_CAPITAL : SettlementPlanner.HALF_VILLAGE;
		return new GroundPad(x, z, half, half, surfaceY);
	}
}
