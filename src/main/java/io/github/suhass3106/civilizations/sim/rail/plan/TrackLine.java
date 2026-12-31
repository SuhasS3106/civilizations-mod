package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;

record TrackLine(TrackPlan plan, List<Knot> knots, List<CubicBezier3D> segments) {
	record Knot(double s, Vec3d at, double heading, boolean isLevel) {
		Knot atHeight(double y) {
			return new Knot(s, new Vec3d(at.x(), y, at.z()), heading, isLevel);
		}
	}

	static TrackLine of(TrackPlan plan, List<Knot> knots) {
		List<CubicBezier3D> segments = new ArrayList<>();
		for (int i = 0; i + 1 < knots.size(); i++) {
			Knot from = knots.get(i);
			Knot to = knots.get(i + 1);
			double handle = handle(to.s - from.s, to.heading - from.heading);
			segments.add(new CubicBezier3D(from.at, from.at.add(tangent(knots, i).scale(handle)),
				to.at.subtract(tangent(knots, i + 1).scale(handle)), to.at));
		}
		return new TrackLine(plan, knots, segments);
	}

	private static double handle(double length, double turn) {
		return turn == 0 ? length / 3 : 4.0 / 3 * Math.tan(turn / 4) * length / turn;
	}

	private static Vec3d tangent(List<Knot> knots, int i) {
		Vec3d flat = TrackPlan.direction(knots.get(i).heading);
		if (knots.get(i).isLevel) {
			return flat;
		}
		Knot before = knots.get(i - 1);
		Knot after = knots.get(i + 1);
		return flat.add(Vec3d.UP.scale((after.at.y() - before.at.y()) / (after.s - before.s)));
	}

	Vec3d at(double s) {
		int i = 0;
		while (i < segments.size() - 1 && knots.get(i + 1).s < s) {
			i++;
		}
		double from = knots.get(i).s;
		return segments.get(i).point(Math.clamp((s - from) / (knots.get(i + 1).s - from), 0, 1));
	}

	Vec3d right(double s) {
		return TrackPlan.direction(plan.pieceAt(s).headingAt(s)).cross(Vec3d.UP);
	}
}
