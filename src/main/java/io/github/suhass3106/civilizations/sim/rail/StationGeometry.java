package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StationGeometry {
	public static final int THROAT_LENGTH = 40;
	private static final int RESERVE_MARGIN = 2;

	private StationGeometry() {
	}

	public static List<WorldPort> worldPorts(List<TrackPort> ports, Pos origin) {
		return ports.stream()
			.map(p -> new WorldPort(new Vec3d(origin.x() + p.localPos().x() + 0.5, origin.y() + p.localPos().y(),
				origin.z() + p.localPos().z() + 0.5), p.outward(), p.trackIndex(), p.passing()))
			.toList();
	}

	public static List<JunctionSpec> junctions(List<WorldPort> level5Ports) {
		return level5Ports.stream()
			.map(WorldPort::outward)
			.distinct()
			.sorted()
			.map(outward -> junction(level5Ports, outward))
			.toList();
	}

	public static List<CubicBezier3D> throatSegments(WorldPort end, WorldPort otherEnd, JunctionSpec node) {
		Vec3d p0 = node.position();
		Vec3d p3 = end.position();
		Vec3d outward = node.outward().vector();
		double handle = Math.abs(p0.subtract(p3).dot(outward)) / 3;
		CubicBezier3D sCurve = new CubicBezier3D(p0, p0.subtract(outward.scale(handle)),
			p3.add(outward.scale(handle)), p3);
		CubicBezier3D platform = CubicBezier3D.line(p3, p3.lerp(otherEnd.position(), 0.5));
		return List.of(sCurve, platform);
	}

	public static Set<Pos> reservedColumns(List<WorldPort> level5Ports) {
		Set<Pos> columns = new HashSet<>();
		for (JunctionSpec junction : junctions(level5Ports)) {
			columns.addAll(reservedColumns(level5Ports, junction));
		}
		return columns;
	}

	public static Set<Pos> reservedColumns(List<WorldPort> level5Ports, JunctionSpec node) {
		List<WorldPort> side = level5Ports.stream().filter(p -> p.outward() == node.outward()).toList();
		CardinalDir outward = node.outward();
		int portAlong = (int) Math.floor(axisCoord(side.get(0).position(), outward));
		int nodeAlong = (int) Math.floor(axisCoord(node.position(), outward));
		int minAcross = side.stream().mapToInt(p -> (int) Math.floor(across(p.position(), outward))).min().orElseThrow();
		int maxAcross = side.stream().mapToInt(p -> (int) Math.floor(across(p.position(), outward))).max().orElseThrow();
		Set<Pos> columns = new HashSet<>();
		for (int a = Math.min(portAlong, nodeAlong); a <= Math.max(portAlong, nodeAlong); a++) {
			for (int c = minAcross - RESERVE_MARGIN; c <= maxAcross + RESERVE_MARGIN; c++) {
				columns.add(outward.dx() != 0 ? new Pos(a, 0, c) : new Pos(c, 0, a));
			}
		}
		return columns;
	}

	public static double minRadius(RailSpline spline, double step) {
		double min = Double.POSITIVE_INFINITY;
		for (double s = 0; s + 2 * step <= spline.length(); s += step) {
			min = Math.min(min, radius(spline.sampleAt(s), spline.sampleAt(s + step), spline.sampleAt(s + 2 * step)));
		}
		return min;
	}

	public static double radius(Vec3d p0, Vec3d p1, Vec3d p2) {
		Vec3d a = p1.subtract(p0);
		Vec3d b = p2.subtract(p1);
		Vec3d c = p2.subtract(p0);
		double twiceArea = a.cross(b).length();
		return twiceArea < 1e-12 ? Double.POSITIVE_INFINITY : a.length() * b.length() * c.length() / (2 * twiceArea);
	}

	private static JunctionSpec junction(List<WorldPort> ports, CardinalDir outward) {
		List<WorldPort> side = ports.stream().filter(p -> p.outward() == outward).toList();
		double end = side.stream().mapToDouble(p -> along(p.position(), outward)).max().orElseThrow();
		double min = side.stream().mapToDouble(p -> across(p.position(), outward)).min().orElseThrow();
		double max = side.stream().mapToDouble(p -> across(p.position(), outward)).max().orElseThrow();
		double nodeAlong = (end + THROAT_LENGTH) * (outward.dx() + outward.dz());
		double middle = (min + max) / 2;
		double y = side.get(0).position().y();
		Vec3d position = outward.dx() != 0 ? new Vec3d(nodeAlong, y, middle) : new Vec3d(middle, y, nodeAlong);
		return new JunctionSpec(position, outward);
	}

	private static double along(Vec3d position, CardinalDir outward) {
		return position.dot(outward.vector());
	}

	private static double axisCoord(Vec3d position, CardinalDir outward) {
		return outward.dx() != 0 ? position.x() : position.z();
	}

	private static double across(Vec3d position, CardinalDir outward) {
		return outward.dx() != 0 ? position.z() : position.x();
	}
}
