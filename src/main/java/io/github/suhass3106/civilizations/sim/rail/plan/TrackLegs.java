package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.DoubleStream;

final class TrackLegs {
	private static final double PARALLEL = 1e-9;
	private static final double SAME_LINE = 1e-6;
	private static final double[] PLACES_FOR_A_SHIFT = {0.5, 0.25, 0.75, 0.15, 0.85};
	private static final double SHIFT_SLACK = 0.97;

	private TrackLegs() {
	}

	private record Leg(Vec3d through, double heading) {
		Vec3d direction() {
			return TrackPlan.direction(heading);
		}

		Optional<Vec3d> meets(Leg next) {
			double turned = cross(direction(), next.direction());
			return Math.abs(turned) < PARALLEL ? Optional.empty()
				: Optional.of(at(cross(next.through.subtract(through), next.direction()) / turned));
		}

		Vec3d at(double along) {
			return through.add(direction().scale(along));
		}
	}

	static List<TrackPlan> through(LineBrief brief, List<Waypoint> path, double widening) {
		Leg first = new Leg(flat(brief.from().position()), headingOut(brief.from()));
		Leg last = new Leg(flat(brief.to().position()), headingIn(brief.to()));
		List<Leg> legs = new ArrayList<>(List.of(first));
		for (int i = 1; i < path.size(); i++) {
			Vec3d from = centre(path.get(i - 1));
			Leg leg = new Leg(from, heading(centre(path.get(i)).subtract(from)));
			if (!isSameWay(legs.getLast(), leg)) {
				legs.add(leg);
			}
		}
		if (legs.size() > 1 && isSameWay(legs.getLast(), last)) {
			legs.removeLast();
		}
		if (!isSameWay(legs.getLast(), last)) {
			legs.add(last);
			return plan(legs, brief, widening).stream().toList();
		}
		return DoubleStream.of(PLACES_FOR_A_SHIFT).boxed()
			.flatMap(place -> plan(shifted(first, last, place, brief.tightestCurve()), brief, widening).stream()).toList();
	}

	private static List<Leg> shifted(Leg first, Leg last, double place, double radius) {
		Vec3d between = last.through.subtract(first.through);
		double aside = cross(first.direction(), between);
		if (Math.abs(aside) < SAME_LINE) {
			return List.of(first);
		}
		double turn = Math.min(Math.PI / 4, SHIFT_SLACK * Math.acos(Math.max(0, 1 - Math.abs(aside) / (2 * radius))));
		Vec3d middle = first.at(first.direction().dot(between) * place).add(right(first.direction()).scale(aside / 2));
		return List.of(first, new Leg(middle, first.heading + Math.signum(aside) * turn), last);
	}

	private static Optional<TrackPlan> plan(List<Leg> legs, LineBrief brief, double widening) {
		int bends = legs.size() - 1;
		Vec3d[] corners = new Vec3d[bends + 2];
		corners[0] = legs.getFirst().through;
		corners[bends + 1] = flat(brief.to().position());
		double[] turns = new double[bends];
		double[] least = new double[bends];
		for (int k = 0; k < bends; k++) {
			Optional<Vec3d> corner = legs.get(k).meets(legs.get(k + 1));
			if (corner.isEmpty()) {
				return Optional.empty();
			}
			corners[k + 1] = corner.get();
			turns[k] = Math.IEEEremainder(legs.get(k + 1).heading - legs.get(k).heading, 2 * Math.PI);
			least[k] = LineBrief.cutFromACorner(brief.tightestCurve(), turns[k]);
		}
		double[] cuts = new double[bends];
		for (int k = 0; k < bends; k++) {
			cuts[k] = least[k] * widening;
		}
		double[] rooms = new double[bends + 1];
		for (int leg = 0; leg <= bends; leg++) {
			double leadOut = (leg == 0 ? RailSplineFitter.LEAD_OUT : 0) + (leg == bends ? RailSplineFitter.LEAD_OUT : 0);
			rooms[leg] = corners[leg + 1].subtract(corners[leg]).dot(legs.get(leg).direction());
			double before = leg == 0 ? 0 : least[leg - 1];
			double after = leg == bends ? 0 : least[leg];
			double spare = rooms[leg] - leadOut - before - after;
			if (spare < 0) {
				return Optional.empty();
			}
			if (leg > 0) {
				cuts[leg - 1] = Math.min(cuts[leg - 1], before + spare / 2);
			}
			if (leg < bends) {
				cuts[leg] = Math.min(cuts[leg], after + spare / 2);
			}
		}
		List<double[]> parts = new ArrayList<>();
		for (int leg = 0; leg <= bends; leg++) {
			double before = leg == 0 ? 0 : cuts[leg - 1];
			double after = leg == bends ? 0 : cuts[leg];
			parts.add(new double[] {rooms[leg] - before - after, 0});
			if (leg < bends) {
				double radius = cuts[leg] / Math.tan(Math.abs(turns[leg]) / 2);
				parts.add(new double[] {radius * Math.abs(turns[leg]), turns[leg]});
			}
		}
		return Optional.of(TrackPlan.of(corners[0], legs.getFirst().heading, parts));
	}

	private static boolean isSameWay(Leg one, Leg other) {
		return Math.abs(cross(one.direction(), other.direction())) < PARALLEL
			&& one.direction().dot(other.direction()) > 0;
	}

	private static double headingOut(JunctionSpec end) {
		return heading(end.outward().vector());
	}

	private static double headingIn(JunctionSpec end) {
		return heading(end.outward().opposite().vector());
	}

	private static double heading(Vec3d direction) {
		return Math.atan2(direction.z(), direction.x());
	}

	private static Vec3d centre(Waypoint cell) {
		return new Vec3d(cell.x() + 0.5, 0, cell.z() + 0.5);
	}

	private static Vec3d flat(Vec3d position) {
		return new Vec3d(position.x(), 0, position.z());
	}

	private static Vec3d right(Vec3d direction) {
		return new Vec3d(-direction.z(), 0, direction.x());
	}

	private static double cross(Vec3d a, Vec3d b) {
		return a.x() * b.z() - a.z() * b.x();
	}
}
