package io.github.suhass3106.civilizations.sim.world;

import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

public final class GroundShape {
	public static final int APRON = 48;
	public static final int BLEND = 192;
	public static final int REACH = APRON + BLEND;
	public static final int SOLID_DEPTH = 12;
	public static final double STRENGTH = 4.0;

	private static final int APRON_SCALE = 64;

	private final List<GroundPad> pads;
	private final IntBinaryOperator naturalY;

	public record Column(double surfaceY, double weight) {
	}

	public GroundShape(List<GroundPad> pads, IntBinaryOperator naturalY) {
		this.pads = List.copyOf(pads);
		this.naturalY = naturalY;
	}

	public static double apron(int x, int z) {
		return APRON * SmoothNoise.at(x, z, APRON_SCALE);
	}

	public Optional<Column> at(int x, int z) {
		double naturalShare = 1;
		double pull = 0;
		double pulledY = 0;
		for (GroundPad pad : pads) {
			double distance = pad.distance(x, z);
			if (distance >= REACH) {
				continue;
			}
			double share = SmoothNoise.smooth(Math.clamp((distance - apron(x, z)) / BLEND, 0, 1));
			if (share == 0) {
				return Optional.of(new Column(pad.surfaceY(), 1));
			}
			double padPull = (1 - share) / share;
			naturalShare *= share;
			pull += padPull;
			pulledY += padPull * pad.surfaceY();
		}
		if (pull == 0) {
			return Optional.empty();
		}
		double padY = pulledY / pull;
		double surfaceY = padY + (naturalY.applyAsInt(x, z) - padY) * naturalShare;
		return Optional.of(new Column(surfaceY, 1 - naturalShare));
	}

	public static double density(Column column, int y) {
		double above = y - column.surfaceY();
		if (above > 0) {
			return -STRENGTH * column.weight() * Math.min(1, above);
		}
		return above >= -SOLID_DEPTH ? STRENGTH * column.weight() : 0;
	}
}
