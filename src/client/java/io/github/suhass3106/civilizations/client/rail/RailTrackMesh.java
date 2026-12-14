package io.github.suhass3106.civilizations.client.rail;

import io.github.suhass3106.civilizations.client.rail.Quad.Part;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public final class RailTrackMesh {
	public static final int FLOATS_PER_VERTEX = 8;
	public static final double WINDOW = 32;
	private static final float[][] CORNER_UV = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};

	private RailTrackMesh() {
	}

	public static float[] build(RailSpline spline, double from, double to, Vec3d origin) {
		List<Quad> quads = RailGeometry.window(spline, from, to);
		float[] out = new float[quads.size() * 4 * FLOATS_PER_VERTEX];
		int i = 0;
		for (Quad quad : quads) {
			Vec3d normal = quad.b().subtract(quad.a()).cross(quad.d().subtract(quad.a())).normalize();
			float u0 = quad.part() == Part.SLEEPER ? 0.5F : 0;
			float v0 = quad.part() == Part.BALLAST ? 0.5F : 0;
			List<Vec3d> corners = quad.corners();
			for (int k = 0; k < 4; k++) {
				Vec3d p = corners.get(k);
				out[i++] = (float) (p.x() - origin.x());
				out[i++] = (float) (p.y() - origin.y());
				out[i++] = (float) (p.z() - origin.z());
				out[i++] = u0 + CORNER_UV[k][0] * 0.5F;
				out[i++] = v0 + CORNER_UV[k][1] * 0.5F;
				out[i++] = (float) normal.x();
				out[i++] = (float) normal.y();
				out[i++] = (float) normal.z();
			}
		}
		return out;
	}
}
