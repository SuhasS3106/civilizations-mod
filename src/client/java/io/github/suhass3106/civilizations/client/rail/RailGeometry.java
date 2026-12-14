package io.github.suhass3106.civilizations.client.rail;

import io.github.suhass3106.civilizations.client.rail.Quad.Part;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import java.util.ArrayList;
import java.util.List;

public final class RailGeometry {
	public static final double GAUGE = 1.0;
	public static final double RAIL_WIDTH = 0.1;
	public static final double RAIL_HEIGHT = 0.12;
	public static final double SLEEPER_SPACING = 0.75;
	public static final double SLEEPER_LENGTH = 1.8;
	public static final double SLEEPER_WIDTH = 0.25;
	public static final double SLEEPER_HEIGHT = 0.1;
	public static final double BALLAST_WIDTH = 2.6;
	public static final double BALLAST_DEPTH = 0.12;
	public static final double STEP = 0.5;

	private RailGeometry() {
	}

	private record Frame(Vec3d centre, Vec3d along, Vec3d right) {
		static Frame at(RailSpline spline, double s) {
			Vec3d right = ChunkIndex.right(spline, s);
			return new Frame(spline.sampleAt(s), right.cross(Vec3d.UP).scale(-1), right);
		}

		Vec3d point(double lateral, double height) {
			return centre.add(right.scale(lateral)).add(Vec3d.UP.scale(height));
		}
	}

	public static List<Quad> window(RailSpline spline, double from, double to) {
		List<Quad> quads = new ArrayList<>();
		double end = Math.min(to, spline.length());
		if (end <= from) {
			return quads;
		}
		for (double s = from; s < end - 1e-9; s += STEP) {
			Frame a = Frame.at(spline, s);
			Frame b = Frame.at(spline, Math.min(s + STEP, end));
			sweep(quads, a, b, -BALLAST_WIDTH / 2, BALLAST_WIDTH / 2, -BALLAST_DEPTH, 0, Part.BALLAST);
			for (double side : new double[] {-GAUGE / 2, GAUGE / 2}) {
				sweep(quads, a, b, side - RAIL_WIDTH / 2, side + RAIL_WIDTH / 2,
					SLEEPER_HEIGHT, SLEEPER_HEIGHT + RAIL_HEIGHT, Part.RAIL);
			}
		}
		for (double s = Math.ceil(from / SLEEPER_SPACING - 1e-9) * SLEEPER_SPACING; s < end - 1e-9; s += SLEEPER_SPACING) {
			Frame f = Frame.at(spline, s);
			Frame a = new Frame(f.centre.subtract(f.along.scale(SLEEPER_WIDTH / 2)), f.along, f.right);
			Frame b = new Frame(f.centre.add(f.along.scale(SLEEPER_WIDTH / 2)), f.along, f.right);
			sweep(quads, a, b, -SLEEPER_LENGTH / 2, SLEEPER_LENGTH / 2, 0, SLEEPER_HEIGHT, Part.SLEEPER);
		}
		return quads;
	}

	private static void sweep(List<Quad> quads, Frame a, Frame b, double l, double r, double bottom,
			double top, Part part) {
		Vec3d a0 = a.point(l, bottom);
		Vec3d a1 = a.point(r, bottom);
		Vec3d a2 = a.point(r, top);
		Vec3d a3 = a.point(l, top);
		Vec3d b0 = b.point(l, bottom);
		Vec3d b1 = b.point(r, bottom);
		Vec3d b2 = b.point(r, top);
		Vec3d b3 = b.point(l, top);
		quads.add(new Quad(a3, a2, b2, b3, part));
		quads.add(new Quad(a0, b0, b1, a1, part));
		quads.add(new Quad(a0, a3, b3, b0, part));
		quads.add(new Quad(a1, b1, b2, a2, part));
		quads.add(new Quad(a0, a1, a2, a3, part));
		quads.add(new Quad(b0, b3, b2, b1, part));
	}
}
