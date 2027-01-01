package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class RailColumns {
	public static final double HALF_WIDTH = 2.5;
	public static final double LINING_REACH = 1.0;
	public static final int TUNNEL_GAP = 6;
	public static final int BRIDGE_GAP = 4;
	public static final int BANK_HEIGHT = 8;
	public static final int HIGHEST_BANK = 16;
	private static final double SAMPLE_STEP = 0.25;
	private static final double SNAP = 1e-6;

	private RailColumns() {
	}

	public static double bedTop(double trackY) {
		return Math.floor(16 * trackY + SNAP) / 16;
	}

	public static int bankHeight(boolean isOnASpan) {
		return isOnASpan ? BRIDGE_GAP : HIGHEST_BANK;
	}

	public static ColumnCase kind(double gap, boolean water, int bankHeight) {
		if (water || gap < -bankHeight) {
			return ColumnCase.BRIDGE;
		}
		if (gap > TUNNEL_GAP) {
			return ColumnCase.TUNNEL;
		}
		if (gap >= 1) {
			return ColumnCase.CUTTING;
		}
		if (gap <= -1) {
			return ColumnCase.EMBANKMENT;
		}
		return ColumnCase.AT_GRADE;
	}

	public static double reach(ColumnCase kind, double gap) {
		if (kind == ColumnCase.CUTTING || kind == ColumnCase.EMBANKMENT) {
			return Math.clamp(Math.abs(gap), LINING_REACH, BANK_HEIGHT);
		}
		return LINING_REACH;
	}

	static int blocksFromTheTrack(double outside) {
		return (int) Math.round(outside + HALF_WIDTH);
	}

	public static List<Column> of(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain) {
		RailSpline spline = edge.spline();
		double from = Math.max(0, s0 - ChunkIndex.BAND);
		double to = Math.min(spline.length(), s1 + ChunkIndex.BAND);
		int count = (int) Math.ceil((to - from) / SAMPLE_STEP) + 1;
		double[] ss = new double[count];
		Vec3d[] points = new Vec3d[count];
		for (int k = 0; k < count; k++) {
			ss[k] = Math.min(to, from + k * SAMPLE_STEP);
			points[k] = spline.sampleAt(ss[k]);
		}
		List<Column> columns = new ArrayList<>();
		for (int dx = 0; dx < 16; dx++) {
			for (int dz = 0; dz < 16; dz++) {
				int x = chunk.x() * 16 + dx;
				int z = chunk.z() * 16 + dz;
				column(edge, ss, points, x, z, s0, s1, terrain, columns);
			}
		}
		columns.sort(Comparator.comparingDouble(Column::s).thenComparingInt(Column::x).thenComparingInt(Column::z));
		return columns;
	}

	private static double across(Vec3d centre, Vec3d right, double x, double z) {
		return (x - centre.x()) * right.x() + (z - centre.z()) * right.z();
	}

	private record Beside(Vec3d track, double across) {
		static Beside of(Vec3d track, Vec3d right, Vec3d at) {
			return new Beside(track, Math.abs(RailColumns.across(track, right, at.x(), at.z())));
		}
	}

	private static Beside beside(RailEdge edge, int lane, double along, Vec3d firstTrack, Vec3d right, Vec3d at) {
		if (edge.kind == EdgeKind.MAIN || lane == RailEdge.FIRST_TRACK) {
			return Beside.of(firstTrack.add(right.scale(edge.across(lane, along))), right, at);
		}
		RailSpline track = edge.spline(lane);
		double s = track.distanceNear(at);
		return Beside.of(track.sampleAt(s), track.right(s), at);
	}

	private static void column(RailEdge edge, double[] ss, Vec3d[] points, int x, int z,
			double s0, double s1, RailTerrain terrain, List<Column> out) {
		double cx = x + 0.5;
		double cz = z + 0.5;
		int best = 0;
		double bestDistance = Double.MAX_VALUE;
		for (int k = 0; k < points.length; k++) {
			double dx = points[k].x() - cx;
			double dz = points[k].z() - cz;
			double d = dx * dx + dz * dz;
			if (d < bestDistance) {
				bestDistance = d;
				best = k;
			}
		}
		double s = ss[best];
		if (s <= s0 || s > s1) {
			return;
		}
		Vec3d centre = points[best];
		Vec3d right = edge.spline().right(s);
		Vec3d at = new Vec3d(cx, centre.y(), cz);
		Beside nearest = Stream.concat(edge.lanes().stream().map(lane -> beside(edge, lane, s, centre, right, at)),
				edge.bridgeAcross(s).stream().map(across -> Beside.of(centre.add(right.scale(across)), right, at)))
			.min(Comparator.comparingDouble(Beside::across)).orElseThrow();
		double outside = nearest.across() - HALF_WIDTH;
		int centreX = (int) Math.floor(nearest.track().x());
		int centreZ = (int) Math.floor(nearest.track().z());
		double gap = terrain.groundY(centreX, centreZ) - centre.y();
		boolean isOnASpan = edge.kind == EdgeKind.THROAT || edge.bridges.stream().anyMatch(span -> span.contains(s));
		ColumnCase kind = kind(gap, terrain.water(centreX, centreZ), bankHeight(isOnASpan));
		boolean wide = edge.bridges.stream().anyMatch(b -> b.style() == BridgeStyle.CANTILEVER && b.contains(s))
			&& blocksFromTheTrack(outside) <= BridgeSpan.HALF_WIDTH;
		if (wide || outside <= reach(kind, gap)) {
			out.add(new Column(x, z, s, outside, centre.y(), kind));
		}
	}
}
