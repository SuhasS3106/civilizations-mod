package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ArchPath {
	public static final double SPACING = 16;

	private static final double STEP = 4;
	private static final double MAX_STRAIGHT = 1024;

	private ArchPath() {
	}

	public static double length(double distance, double turn, double radius) {
		return 4 * radius * turn + 2 * straight(distance, turn, radius);
	}

	public static Optional<List<Waypoint>> between(TerrainProbe probe, Vec3d a, Vec3d b, double turn, double radius,
		int side) {
		double dx = b.x() - a.x();
		double dz = b.z() - a.z();
		double straight = straight(Math.hypot(dx, dz), turn, radius);
		if (!(straight >= 0 && straight <= MAX_STRAIGHT)) {
			return Optional.empty();
		}
		double[][] parts = {{radius, turn}, {straight, 0}, {radius, -2 * turn}, {straight, 0}, {radius, turn}};
		double heading = Math.atan2(dz, dx);
		double x = a.x();
		double z = a.z();
		List<Waypoint> path = new ArrayList<>();
		path.add(waypoint(probe, x, z));
		double sinceLast = 0;
		for (double[] part : parts) {
			double length = part[1] == 0 ? part[0] : part[0] * Math.abs(part[1]);
			int steps = (int) Math.ceil(length / STEP);
			for (int i = 0; i < steps; i++) {
				double ds = length / steps;
				if (part[1] != 0) {
					heading += side * Math.signum(part[1]) * ds / part[0];
				}
				x += Math.cos(heading) * ds;
				z += Math.sin(heading) * ds;
				sinceLast += ds;
				if (sinceLast >= SPACING) {
					path.add(waypoint(probe, x, z));
					sinceLast = 0;
				}
			}
		}
		Waypoint end = waypoint(probe, b.x(), b.z());
		if (path.size() > 1 && Math.hypot(end.x() - path.getLast().x(), end.z() - path.getLast().z()) < SPACING / 2) {
			path.removeLast();
		}
		path.add(end);
		return Optional.of(path);
	}

	private static double straight(double distance, double turn, double radius) {
		return (distance - 4 * radius * Math.sin(turn)) / (2 * Math.cos(turn));
	}

	private static Waypoint waypoint(TerrainProbe probe, double x, double z) {
		int ix = (int) Math.round(x);
		int iz = (int) Math.round(z);
		return new Waypoint(ix, iz, probe.groundY(ix, iz), probe.river(ix, iz));
	}
}
