package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

final class TrackArcs {
	private static final int RIGHT = 1;
	private static final int LEFT = -1;
	private static final double FULL_TURN = 2 * Math.PI;
	private static final double NO_TURN = 1e-6;

	private TrackArcs() {
	}

	static List<TrackPlan> between(JunctionSpec from, JunctionSpec to, double radius) {
		return Stream.of(RIGHT, LEFT).flatMap(first -> Stream.of(RIGHT, LEFT)
			.flatMap(last -> plan(from, to, radius, first, last).stream())).toList();
	}

	private static Optional<TrackPlan> plan(JunctionSpec from, JunctionSpec to, double radius, int first, int last) {
		double lead = RailSplineFitter.LEAD_OUT;
		double headingOut = heading(from.outward().vector());
		double headingIn = heading(to.outward().opposite().vector());
		Vec3d start = from.position().flat();
		Vec3d centre = start.add(from.outward().vector().scale(lead)).add(aside(headingOut).scale(first * radius));
		Vec3d lastCentre = to.position().flat().add(to.outward().vector().scale(lead))
			.add(aside(headingIn).scale(last * radius));
		Vec3d between = lastCentre.subtract(centre);
		double across = (last - first) * radius;
		double square = between.dot(between) - across * across;
		if (square < 0) {
			return Optional.empty();
		}
		double straight = Math.sqrt(square);
		double heading = heading(between) - Math.atan2(across, straight);
		double turnOut = turn(first, heading - headingOut);
		double turnIn = turn(last, headingIn - heading);
		return Optional.of(TrackPlan.of(start, headingOut, List.of(new double[] {lead, 0},
			new double[] {radius * Math.abs(turnOut), turnOut}, new double[] {straight, 0},
			new double[] {radius * Math.abs(turnIn), turnIn}, new double[] {lead, 0})));
	}

	private static double turn(int side, double wanted) {
		double turned = (side * wanted % FULL_TURN + FULL_TURN) % FULL_TURN;
		return turned < NO_TURN || FULL_TURN - turned < NO_TURN ? 0 : side * turned;
	}

	private static Vec3d aside(double heading) {
		return new Vec3d(-Math.sin(heading), 0, Math.cos(heading));
	}

	private static double heading(Vec3d direction) {
		return Math.atan2(direction.z(), direction.x());
	}
}
