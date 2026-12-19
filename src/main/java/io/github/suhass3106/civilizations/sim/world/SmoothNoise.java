package io.github.suhass3106.civilizations.sim.world;

public final class SmoothNoise {
	private SmoothNoise() {
	}

	public static double at(int x, int z, int scale) {
		int cellX = Math.floorDiv(x, scale);
		int cellZ = Math.floorDiv(z, scale);
		double alongX = smooth(Math.floorMod(x, scale) / (double) scale);
		double alongZ = smooth(Math.floorMod(z, scale) / (double) scale);
		double near = lerp(alongX, corner(cellX, cellZ), corner(cellX + 1, cellZ));
		double far = lerp(alongX, corner(cellX, cellZ + 1), corner(cellX + 1, cellZ + 1));
		return lerp(alongZ, near, far);
	}

	public static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	private static double lerp(double t, double from, double to) {
		return from + (to - from) * t;
	}

	private static double corner(int cellX, int cellZ) {
		long hash = cellX * 0x9E3779B97F4A7C15L ^ cellZ * 0xC2B2AE3D27D4EB4FL;
		hash = (hash ^ hash >>> 32) * 0xD6E8FEB86659FD93L;
		return (hash >>> 40) / (double) (1 << 24);
	}
}
