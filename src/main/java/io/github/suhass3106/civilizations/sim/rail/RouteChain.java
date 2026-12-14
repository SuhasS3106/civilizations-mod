package io.github.suhass3106.civilizations.sim.rail;

import java.util.List;

public final class RouteChain {
	private final List<RailSpline> splines;
	private final List<Boolean> reversed;
	private final double[] starts;
	private final double length;

	public RouteChain(List<RailSpline> splines, List<Boolean> reversed) {
		if (splines.isEmpty() || splines.size() != reversed.size()) {
			throw new IllegalArgumentException("A route chain needs one direction for each of its splines");
		}
		this.splines = List.copyOf(splines);
		this.reversed = List.copyOf(reversed);
		this.starts = new double[splines.size()];
		double total = 0;
		for (int i = 0; i < splines.size(); i++) {
			starts[i] = total;
			total += splines.get(i).length();
		}
		this.length = total;
	}

	public double length() {
		return length;
	}

	public double startOf(int part) {
		return starts[part];
	}

	public boolean reversed(int part) {
		return reversed.get(part);
	}

	public int parts() {
		return splines.size();
	}

	public int partAt(double s) {
		int part = 0;
		while (part + 1 < starts.length && starts[part + 1] <= s) {
			part++;
		}
		return part;
	}

	public Vec3d sampleAt(double s) {
		int part = partAt(s);
		return splines.get(part).sampleAt(localDistance(part, s));
	}

	public Vec3d tangentAt(double s) {
		int part = partAt(s);
		Vec3d tangent = splines.get(part).tangentAt(localDistance(part, s));
		return reversed.get(part) ? tangent.scale(-1) : tangent;
	}

	private double localDistance(int part, double s) {
		double along = s - starts[part];
		return reversed.get(part) ? splines.get(part).length() - along : along;
	}
}
