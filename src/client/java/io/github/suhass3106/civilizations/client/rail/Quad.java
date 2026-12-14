package io.github.suhass3106.civilizations.client.rail;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public record Quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, Part part) {
	public enum Part {
		RAIL,
		SLEEPER,
		BALLAST
	}

	public List<Vec3d> corners() {
		return List.of(a, b, c, d);
	}
}
