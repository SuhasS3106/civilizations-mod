package io.github.suhass3106.civilizations.sim;

import java.util.List;

public record Pos(int x, int y, int z) {
	public Pos offset(int dx, int dy, int dz) {
		return new Pos(x + dx, y + dy, z + dz);
	}

	public List<Pos> neighbours4() {
		return List.of(offset(1, 0, 0), offset(-1, 0, 0), offset(0, 0, 1), offset(0, 0, -1));
	}

	public List<Pos> neighbours6() {
		return List.of(
			offset(1, 0, 0), offset(-1, 0, 0), offset(0, 1, 0), offset(0, -1, 0), offset(0, 0, 1), offset(0, 0, -1));
	}

	public double horizontalDistance(Pos other) {
		double dx = x - other.x;
		double dz = z - other.z;
		return Math.sqrt(dx * dx + dz * dz);
	}
}
