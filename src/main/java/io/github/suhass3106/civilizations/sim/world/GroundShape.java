package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

public final class GroundShape {
	public static final int APRON = 20;
	public static final int BLEND = 192;
	public static final int REACH = APRON + BLEND;
	public static final int SOLID_DEPTH = 12;
	public static final double STRENGTH = 4.0;
	public static final int ROAD_SLOPE = 3;
	public static final int PRELIMINARY_DEPTH = 8;

	private static final int APRON_SCALE = 48;

	private final List<GroundPad> pads;
	private final List<RoadColumn> paths;
	private final IntBinaryOperator naturalY;

	public record Column(double surfaceY, double weight) {
		public int preliminaryY() {
			return (int) Math.floor(surfaceY) - PRELIMINARY_DEPTH;
		}
	}

	public record Fill(Column column, double bottomY) {
		public double density(int y) {
			double above = y - column.surfaceY();
			if (above > 0) {
				return -STRENGTH * column.weight() * Math.min(1, above);
			}
			return y >= bottomY ? STRENGTH * column.weight() : 0;
		}
	}

	public GroundShape(List<GroundPad> pads, IntBinaryOperator naturalY) {
		this(pads, List.of(), naturalY);
	}

	public GroundShape(List<GroundPad> pads, List<RoadColumn> roads, IntBinaryOperator naturalY) {
		this.pads = List.copyOf(pads);
		this.paths = roads.stream().filter(column -> !column.bridge()).toList();
		this.naturalY = naturalY;
	}

	public static double apron(int x, int z) {
		return APRON * SmoothNoise.at(x, z, APRON_SCALE);
	}

	public Optional<Column> at(int x, int z) {
		Optional<Column> padGround = padGround(x, z);
		RoadColumn path = null;
		double nearest = ROAD_SLOPE + 1;
		for (RoadColumn column : paths) {
			double distance = Math.hypot(column.x() - x, column.z() - z);
			if (distance < nearest) {
				nearest = distance;
				path = column;
			}
		}
		if (path == null) {
			return padGround;
		}
		double share = SmoothNoise.smooth(nearest / (ROAD_SLOPE + 1));
		if (share == 0) {
			return Optional.of(new Column(path.y(), 1));
		}
		Column beside = padGround.orElseGet(() -> new Column(naturalY.applyAsInt(x, z), 0));
		return Optional.of(new Column(path.y() + (beside.surfaceY() - path.y()) * share,
			1 - (1 - beside.weight()) * share));
	}

	public Optional<Fill> fill(int x, int z) {
		return at(x, z).map(column ->
			new Fill(column, Math.min(column.surfaceY(), naturalY.applyAsInt(x, z)) - SOLID_DEPTH));
	}

	private Optional<Column> padGround(int x, int z) {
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
}
