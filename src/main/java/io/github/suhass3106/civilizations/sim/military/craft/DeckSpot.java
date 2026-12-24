package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarInterior;

public record DeckSpot(double along, double across) {
	private static final double EDGE = 0.5;

	public DeckSpot walk(float playerYaw, float hullYaw, boolean forward, boolean backward, boolean left, boolean right,
			double length, double width) {
		double[] step = CarInterior.walkStep(playerYaw, hullYaw, forward, backward, left, right);
		return new DeckSpot(along + step[0], across + step[1]).inside(length, width);
	}

	public DeckSpot inside(double length, double width) {
		double mostAlong = length / 2 - EDGE;
		double mostAcross = width / 2 - EDGE;
		return new DeckSpot(Math.clamp(along, -mostAlong, mostAlong), Math.clamp(across, -mostAcross, mostAcross));
	}

	public Vec3d world(Vec3d hull, double hullYaw, double deckHeight) {
		Vec3d ahead = Heading.forward(hullYaw, 0);
		Vec3d right = new Vec3d(-ahead.z(), 0, ahead.x());
		return hull.add(ahead.scale(along)).add(right.scale(across)).add(new Vec3d(0, deckHeight, 0));
	}

	public static DeckSpot at(Vec3d place, Vec3d hull, double hullYaw) {
		Vec3d ahead = Heading.forward(hullYaw, 0);
		Vec3d way = place.subtract(hull);
		return new DeckSpot(way.dot(ahead), way.dot(new Vec3d(-ahead.z(), 0, ahead.x())));
	}

	public double distance(DeckSpot other) {
		return Math.hypot(along - other.along, across - other.across);
	}
}
