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

public final class RailColumns {
	public static final double HALF_WIDTH = 2.5;
	public static final double LINING_REACH = 1.0;
	public static final int TUNNEL_GAP = 6;
	public static final int BRIDGE_GAP = 4;
	private static final double SAMPLE_STEP = 0.25;
	private static final double SNAP = 1e-6;

	private RailColumns() {
	}

	public static double bedTop(double trackY) {
		return Math.floor(16 * trackY + SNAP) / 16;
	}

	public static ColumnCase kind(double gap, boolean water) {
		if (water || gap < -BRIDGE_GAP) {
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
			return Math.max(LINING_REACH, Math.abs(gap));
		}
		return LINING_REACH;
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

	private static double acrossTrack(RailEdge edge, int lane, double acrossFirstTrack, Vec3d at) {
		if (edge.kind == EdgeKind.MAIN || lane == RailEdge.FIRST_TRACK) {
			return acrossFirstTrack - lane * edge.side * RailEdge.TRACK_GAP;
		}
		RailSpline track = edge.spline(lane);
		double s = track.distanceNear(at);
		return across(track.sampleAt(s), track.right(s), at.x(), at.z());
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
		double acrossFirstTrack = across(centre, edge.spline().right(s), cx, cz);
		Vec3d at = new Vec3d(cx, centre.y(), cz);
		double outside = edge.lanes().stream()
			.mapToDouble(lane -> Math.abs(acrossTrack(edge, lane, acrossFirstTrack, at))).min().orElseThrow() - HALF_WIDTH;
		int centreX = (int) Math.floor(centre.x());
		int centreZ = (int) Math.floor(centre.z());
		double gap = terrain.groundY(centreX, centreZ) - centre.y();
		ColumnCase kind = kind(gap, terrain.water(centreX, centreZ));
		boolean wide = edge.bridges.stream().anyMatch(b -> b.style() == BridgeStyle.CANTILEVER && b.contains(s))
			&& outside <= BridgeSpan.HALF_WIDTH + 0.5 - HALF_WIDTH;
		if (wide || outside <= reach(kind, gap)) {
			out.add(new Column(x, z, s, outside, centre.y(), kind));
		}
	}
}
