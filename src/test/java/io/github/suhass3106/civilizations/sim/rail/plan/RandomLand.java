package io.github.suhass3106.civilizations.sim.rail.plan;

import java.util.Random;

final class RandomLand implements TerrainProbe {
	private static final int WATER = 63;
	private static final double RIVER_WIDTH = 0.05;

	private final long seed;

	RandomLand(long seed) {
		this.seed = seed;
	}

	@Override
	public int groundY(int x, int z) {
		if (river(x, z)) {
			return WATER;
		}
		double bank = Math.min(1, (Math.abs(noise(x, z, 260, 3)) - RIVER_WIDTH) * 6);
		double hills = 14 + 18 * noise(x, z, 170, 1) + 6 * noise(x, z, 45, 2);
		return WATER + 1 + (int) Math.max(0, Math.round(bank * hills));
	}

	@Override
	public boolean ocean(int x, int z) {
		return false;
	}

	@Override
	public boolean river(int x, int z) {
		return Math.abs(noise(x, z, 260, 3)) < RIVER_WIDTH;
	}

	private double noise(int x, int z, int size, int layer) {
		int cellX = Math.floorDiv(x, size);
		int cellZ = Math.floorDiv(z, size);
		double alongX = smooth((double) Math.floorMod(x, size) / size);
		double alongZ = smooth((double) Math.floorMod(z, size) / size);
		double north = lerp(corner(cellX, cellZ, layer), corner(cellX + 1, cellZ, layer), alongX);
		double south = lerp(corner(cellX, cellZ + 1, layer), corner(cellX + 1, cellZ + 1, layer), alongX);
		return lerp(north, south, alongZ);
	}

	private double corner(int cellX, int cellZ, int layer) {
		return new Random(seed * 31 + cellX * 73856093L ^ cellZ * 19349663L ^ layer * 83492791L).nextDouble() * 2 - 1;
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private static double lerp(double a, double b, double t) {
		return a + (b - a) * t;
	}
}
