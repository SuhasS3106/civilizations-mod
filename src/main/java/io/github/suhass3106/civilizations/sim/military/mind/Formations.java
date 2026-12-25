package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;

public final class Formations {
	public static final String COLUMN = "column";
	public static final String LINE = "line";
	public static final String LOOSE = "loose";
	public static final String ARC = "arc";
	private static final double CLOSE = 1.5;
	private static final double WIDE = 4;
	private static final int COLUMN_WIDTH = 2;
	private static final int LINE_WIDTH = 6;
	private static final int LOOSE_WIDTH = 4;
	private static final double ARC_RADIUS = 3;
	private static final int SEARCH_RINGS = 4;
	private static final int DIRECTIONS = 8;
	private static final double OWN_ROOM = 0.9;

	private Formations() {
	}

	public static boolean isKnown(String formation) {
		return switch (formation) {
			case COLUMN, LINE, LOOSE, ARC -> true;
			default -> false;
		};
	}

	public static List<Vec3d> places(String formation, int count, Vec3d point, double yaw, SquadGround ground) {
		List<Vec3d> found = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			found.add(goodGround(point.add(offset(formation, i, count, yaw)), found, ground));
		}
		return List.copyOf(found);
	}

	private static Vec3d offset(String formation, int index, int count, double yaw) {
		return switch (formation) {
			case COLUMN -> grid(index, count, COLUMN_WIDTH, CLOSE, yaw);
			case LOOSE -> grid(index, count, LOOSE_WIDTH, WIDE, yaw);
			case ARC -> arc(index, count, yaw);
			default -> grid(index, count, LINE_WIDTH, CLOSE, yaw);
		};
	}

	private static Vec3d grid(int index, int count, int width, double space, double yaw) {
		int row = index / width;
		int inRow = Math.min(width, count - row * width);
		double right = (index % width - (inRow - 1) / 2.0) * space;
		return forward(yaw).scale(-row * space).add(right(yaw).scale(right));
	}

	private static Vec3d arc(int index, int count, double yaw) {
		double radius = Math.max(ARC_RADIUS, (count - 1) * CLOSE / Math.PI);
		double part = count == 1 ? 0.5 : (double) index / (count - 1);
		double angle = Math.PI * part;
		return right(yaw).scale(Math.cos(angle) * radius).add(forward(yaw).scale(-Math.sin(angle) * radius));
	}

	private static Vec3d goodGround(Vec3d wanted, List<Vec3d> taken, SquadGround ground) {
		if (isFree(wanted, taken, ground)) {
			return onGround(wanted, ground);
		}
		for (int ring = 1; ring <= SEARCH_RINGS; ring++) {
			for (int i = 0; i < DIRECTIONS; i++) {
				double angle = 2 * Math.PI * i / DIRECTIONS;
				Vec3d near = wanted.add(new Vec3d(Math.cos(angle) * ring, 0, Math.sin(angle) * ring));
				if (isFree(near, taken, ground)) {
					return onGround(near, ground);
				}
			}
		}
		return wanted;
	}

	private static boolean isFree(Vec3d place, List<Vec3d> taken, SquadGround ground) {
		return ground.canStand(place)
			&& taken.stream().noneMatch(other -> other.subtract(place).horizontalLength() < OWN_ROOM);
	}

	private static Vec3d onGround(Vec3d place, SquadGround ground) {
		return new Vec3d(place.x(), ground.height(place), place.z());
	}

	public static Vec3d forward(double yaw) {
		return new Vec3d(-Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw)));
	}

	public static Vec3d right(double yaw) {
		return new Vec3d(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw)));
	}

	public static double yaw(Vec3d from, Vec3d to) {
		return Math.toDegrees(Math.atan2(from.x() - to.x(), to.z() - from.z()));
	}
}
