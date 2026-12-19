package io.github.suhass3106.civilizations.sim.world;

import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

public final class GroundShape {
	public static final int MIN_SLOPE = 8;
	public static final int MAX_SLOPE = 64;
	public static final int SOLID_DEPTH = 12;
	public static final double STRENGTH = 4.0;

	private final List<GroundPad> pads;
	private final IntBinaryOperator naturalY;

	public record Column(double surfaceY, double weight) {
	}

	public GroundShape(List<GroundPad> pads, IntBinaryOperator naturalY) {
		this.pads = List.copyOf(pads);
		this.naturalY = naturalY;
	}

	public Optional<Column> at(int x, int z) {
		GroundPad nearest = null;
		double nearestT = 1;
		int natural = 0;
		for (GroundPad pad : pads) {
			double distance = pad.distance(x, z);
			if (distance >= MAX_SLOPE) {
				continue;
			}
			natural = naturalY.applyAsInt(x, z);
			double t = distance / Math.clamp(2L * Math.abs(pad.surfaceY() - natural), MIN_SLOPE, MAX_SLOPE);
			if (t < nearestT) {
				nearest = pad;
				nearestT = t;
			}
		}
		if (nearest == null) {
			return Optional.empty();
		}
		double s = nearestT * nearestT * (3 - 2 * nearestT);
		return Optional.of(new Column(nearest.surfaceY() + (natural - nearest.surfaceY()) * s, 1 - s));
	}

	public static double density(Column column, int y) {
		double above = y - column.surfaceY();
		if (above > 0) {
			return -STRENGTH * column.weight() * Math.min(1, above);
		}
		return above >= -SOLID_DEPTH ? STRENGTH * column.weight() : 0;
	}
}
