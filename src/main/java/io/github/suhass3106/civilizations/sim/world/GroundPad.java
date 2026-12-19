package io.github.suhass3106.civilizations.sim.world;

public record GroundPad(int centreX, int centreZ, int halfX, int halfZ, int surfaceY) {
	public double distance(int x, int z) {
		double outsideX = Math.max(0, Math.abs(x - centreX) - halfX);
		double outsideZ = Math.max(0, Math.abs(z - centreZ) - halfZ);
		return Math.sqrt(outsideX * outsideX + outsideZ * outsideZ);
	}
}
