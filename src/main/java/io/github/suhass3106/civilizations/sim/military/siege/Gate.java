package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.stream.IntStream;

public record Gate(int id, int villageId, Pos corner, boolean alongX, int width, int height, boolean open,
		double lost) {
	public static final int LARGEST_SIDE = 9;
	public static final double HEALTH_FOR_A_BLOCK = 20;

	public double full() {
		return width * height * HEALTH_FOR_A_BLOCK;
	}

	public boolean broken() {
		return lost >= full();
	}

	private int sizeX() {
		return alongX ? width : 1;
	}

	private int sizeZ() {
		return alongX ? 1 : width;
	}

	public Vec3d middle() {
		return new Vec3d(corner.x() + sizeX() / 2.0, corner.y() + height / 2.0, corner.z() + sizeZ() / 2.0);
	}

	public double distance(Vec3d place) {
		return new Vec3d(outside(place.x(), corner.x(), sizeX()), outside(place.y(), corner.y(), height),
			outside(place.z(), corner.z(), sizeZ())).length();
	}

	private static double outside(double at, double start, double size) {
		return Math.max(0, Math.max(start - at, at - start - size));
	}

	public boolean covers(Pos pos) {
		return pos.x() >= corner.x() && pos.x() < corner.x() + sizeX()
			&& pos.y() >= corner.y() && pos.y() < corner.y() + height
			&& pos.z() >= corner.z() && pos.z() < corner.z() + sizeZ();
	}

	public List<Pos> blocks() {
		return IntStream.range(0, width * height).mapToObj(i -> corner.offset(alongX ? i % width : 0, i / width,
			alongX ? 0 : i % width)).toList();
	}

	Gate withOpen(boolean newOpen) {
		return new Gate(id, villageId, corner, alongX, width, height, newOpen, lost);
	}

	Gate withLost(double newLost) {
		return new Gate(id, villageId, corner, alongX, width, height, open, Math.clamp(newLost, 0, full()));
	}
}
