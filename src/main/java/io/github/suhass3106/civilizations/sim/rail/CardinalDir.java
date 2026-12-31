package io.github.suhass3106.civilizations.sim.rail;

public enum CardinalDir {
	NORTH(0, -1),
	EAST(1, 0),
	SOUTH(0, 1),
	WEST(-1, 0);

	private final int dx;
	private final int dz;

	CardinalDir(int dx, int dz) {
		this.dx = dx;
		this.dz = dz;
	}

	public static CardinalDir nearest(Vec3d direction) {
		CardinalDir best = EAST;
		for (CardinalDir dir : values()) {
			if (dir.vector().dot(direction) > best.vector().dot(direction)) {
				best = dir;
			}
		}
		return best;
	}

	public int dx() {
		return dx;
	}

	public int dz() {
		return dz;
	}

	public CardinalDir rotate(int quarterTurnsClockwise) {
		return values()[Math.floorMod(ordinal() + quarterTurnsClockwise, 4)];
	}

	public CardinalDir opposite() {
		return rotate(2);
	}

	public Vec3d vector() {
		return new Vec3d(dx, 0, dz);
	}
}
