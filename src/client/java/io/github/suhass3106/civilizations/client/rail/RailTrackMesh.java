package io.github.suhass3106.civilizations.client.rail;

import io.github.suhass3106.civilizations.client.rail.Quad.Part;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;

public final class RailTrackMesh {
	public static final int FLOATS_PER_VERTEX = 8;
	public static final double WINDOW = 32;
	public static final double SLICE = 1.0;
	private static final float[][] CORNER_UV = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
	private static final double LIGHT_OFFSET_Y = 0.5;

	public record Slice(Vec3d samplePos, int vertexStart, int vertexCount) {
	}

	public record Built(float[] vertices, List<Slice> slices, Vec3d min, Vec3d max) {
	}

	private RailTrackMesh() {
	}

	public static float[] build(RailSpline spline, double from, double to, Vec3d origin) {
		return buildWindow(spline, from, to, origin, List.of()).vertices();
	}

	public static Built buildWindow(RailSpline spline, double from, double to, Vec3d origin, List<Double> gaps) {
		double end = Math.min(to, spline.length());
		if (end <= from) {
			return new Built(new float[0], List.of(), origin, origin);
		}
		List<Quad> allQuads = new ArrayList<>();
		List<Slice> slices = new ArrayList<>();
		double minX = Double.POSITIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double minZ = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		double maxZ = Double.NEGATIVE_INFINITY;
		int vertexCursor = 0;
		for (double s = from; s < end - 1e-9; s += SLICE) {
			double sliceEnd = Math.min(s + SLICE, end);
			double middle = (s + sliceEnd) / 2;
			if (!gaps.isEmpty() && gaps.stream().anyMatch(gap -> Math.abs(gap - middle) < RailMaintenance.GAP_RADIUS)) {
				continue;
			}
			List<Quad> quads = RailGeometry.window(spline, s, sliceEnd);
			if (quads.isEmpty()) {
				continue;
			}
			for (Quad quad : quads) {
				for (Vec3d p : quad.corners()) {
					minX = Math.min(minX, p.x());
					minY = Math.min(minY, p.y());
					minZ = Math.min(minZ, p.z());
					maxX = Math.max(maxX, p.x());
					maxY = Math.max(maxY, p.y());
					maxZ = Math.max(maxZ, p.z());
				}
			}
			int count = quads.size() * 4;
			Vec3d centre = spline.sampleAt(middle);
			slices.add(new Slice(new Vec3d(centre.x(), centre.y() + LIGHT_OFFSET_Y, centre.z()), vertexCursor, count));
			vertexCursor += count;
			allQuads.addAll(quads);
		}
		if (allQuads.isEmpty()) {
			return new Built(new float[0], List.of(), origin, origin);
		}
		float[] out = new float[allQuads.size() * 4 * FLOATS_PER_VERTEX];
		int i = 0;
		for (Quad quad : allQuads) {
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
		return new Built(out, List.copyOf(slices), new Vec3d(minX, minY, minZ), new Vec3d(maxX, maxY, maxZ));
	}
}
