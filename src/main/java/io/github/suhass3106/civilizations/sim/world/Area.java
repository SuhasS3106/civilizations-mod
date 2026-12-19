package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;

record Area(int minX, int minZ, int maxX, int maxZ) {
	static Area between(int x1, int z1, int x2, int z2) {
		return new Area(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2));
	}

	static Area square(int half) {
		return new Area(-half, -half, half, half);
	}

	static Area frame(CardinalDir out, int outFrom, int outTo, int sideFrom, int sideTo) {
		CardinalDir side = out.rotate(1);
		return between(
			out.dx() * outFrom + side.dx() * sideFrom, out.dz() * outFrom + side.dz() * sideFrom,
			out.dx() * outTo + side.dx() * sideTo, out.dz() * outTo + side.dz() * sideTo);
	}

	int from(CardinalDir axis) {
		return Math.min(minX * axis.dx() + minZ * axis.dz(), maxX * axis.dx() + maxZ * axis.dz());
	}

	int to(CardinalDir axis) {
		return Math.max(minX * axis.dx() + minZ * axis.dz(), maxX * axis.dx() + maxZ * axis.dz());
	}

	int length(CardinalDir axis) {
		return to(axis) - from(axis) + 1;
	}

	Area shifted(int dx, int dz) {
		return new Area(minX + dx, minZ + dz, maxX + dx, maxZ + dz);
	}

	Area grown(int by) {
		return new Area(minX - by, minZ - by, maxX + by, maxZ + by);
	}

	boolean intersects(Area other) {
		return minX <= other.maxX && maxX >= other.minX && minZ <= other.maxZ && maxZ >= other.minZ;
	}

	boolean contains(Area other) {
		return minX <= other.minX && maxX >= other.maxX && minZ <= other.minZ && maxZ >= other.maxZ;
	}

	boolean contains(int x, int z) {
		return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
	}

	double distanceToCentre() {
		return Math.hypot((minX + maxX) / 2.0, (minZ + maxZ) / 2.0);
	}
}
