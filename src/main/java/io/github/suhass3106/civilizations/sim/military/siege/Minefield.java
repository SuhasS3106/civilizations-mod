package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record Minefield(int id, int kingdomId, String weaponId, Vec3d middle, double radius, int mines) {
	public boolean contains(Vec3d place) {
		return place.subtract(middle).horizontalLength() <= radius;
	}

	double chance(double width, double blocks) {
		return 1 - Math.exp(-mines * width * blocks / (Math.PI * radius * radius));
	}

	Minefield withoutOne() {
		return new Minefield(id, kingdomId, weaponId, middle, radius, mines - 1);
	}
}
