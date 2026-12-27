package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class HullBoxes {
	private static final double CELL = 1;
	private static final double SMALLEST_LENGTH = 3;
	private static final double AIRCRAFT_WIDTH = 2;
	private static final double DRAUGHT = 1.5;
	private static final double BOW_FROM = 0.6;
	private static final double BOW_WIDTH = 0.35;
	private static final double STEP = 0.6;
	private static final double TOUCHES = 0.1;

	public record Box(Vec3d low, Vec3d high) {
	}

	private HullBoxes() {
	}

	public static boolean isSolid(CraftShape shape) {
		return shape.kind() != CraftKind.TETHER && shape.length() >= SMALLEST_LENGTH;
	}

	public static double top(CraftShape shape) {
		return shape.kind() == CraftKind.HULL ? shape.seatHeight() : shape.height();
	}

	private static double bottom(CraftShape shape) {
		return shape.kind() == CraftKind.HULL ? -DRAUGHT : 0;
	}

	static double width(CraftShape shape) {
		return shape.kind().hasAPilot() ? Math.min(AIRCRAFT_WIDTH, shape.width()) : shape.width();
	}

	private static double widthAt(CraftShape shape, double along) {
		double part = Math.abs(along) / (shape.length() / 2.0);
		if (shape.kind() != CraftKind.HULL || part <= BOW_FROM) {
			return width(shape);
		}
		double toTheBow = Math.min(1, (part - BOW_FROM) / (1 - BOW_FROM));
		return width(shape) * (1 - toTheBow * (1 - BOW_WIDTH));
	}

	public static List<Box> near(CraftShape shape, CraftMotion hull, Vec3d place, double reach) {
		List<Box> boxes = new ArrayList<>();
		DeckSpot here = DeckSpot.at(place, hull.position(), hull.yaw());
		double length = shape.length();
		int rows = (int) Math.ceil(length / CELL);
		int columns = (int) Math.ceil(width(shape) / CELL);
		double deep = length / rows;
		double wide = width(shape) / columns;
		double sin = Math.abs(Math.sin(Math.toRadians(hull.yaw())));
		double cos = Math.abs(Math.cos(Math.toRadians(hull.yaw())));
		Vec3d half = new Vec3d((sin * deep + cos * wide) / 2, 0, (cos * deep + sin * wide) / 2);
		for (int row = 0; row < rows; row++) {
			double along = -length / 2 + deep * (row + 0.5);
			if (Math.abs(along - here.along()) > reach + deep) {
				continue;
			}
			double narrow = widthAt(shape, along) / 2;
			for (int column = 0; column < columns; column++) {
				double across = -width(shape) / 2 + wide * (column + 0.5);
				if (Math.abs(across - here.across()) <= reach + wide && Math.abs(across) <= narrow) {
					Vec3d middle = new DeckSpot(along, across).world(hull.position(), hull.yaw(), 0);
					boxes.add(new Box(middle.subtract(half).add(new Vec3d(0, bottom(shape), 0)),
						middle.add(half).add(new Vec3d(0, top(shape), 0))));
				}
			}
		}
		return boxes;
	}

	public static boolean standsOn(CraftShape shape, CraftMotion hull, Vec3d feet, double halfWidth) {
		return Math.abs(feet.y() - hull.position().y() - top(shape)) <= TOUCHES
			&& isWithin(shape, DeckSpot.at(feet, hull.position(), hull.yaw()), halfWidth);
	}

	public static Vec3d carried(CraftShape shape, CraftMotion before, CraftMotion after, Vec3d feet) {
		return DeckSpot.at(feet, before.position(), before.yaw()).world(after.position(), after.yaw(), top(shape));
	}

	public static Optional<Vec3d> pushedOut(CraftShape shape, CraftMotion hull, Vec3d feet, double halfWidth,
			double height) {
		double deck = hull.position().y() + top(shape);
		DeckSpot spot = DeckSpot.at(feet, hull.position(), hull.yaw());
		boolean isBeside = feet.y() >= deck || feet.y() + height <= hull.position().y() + bottom(shape);
		if (isBeside || !isWithin(shape, spot, halfWidth)) {
			return Optional.empty();
		}
		if (deck - feet.y() <= STEP) {
			return Optional.of(new Vec3d(feet.x(), deck, feet.z()));
		}
		double outAlong = shape.length() / 2.0 + halfWidth - Math.abs(spot.along());
		double outAcross = widthAt(shape, spot.along()) / 2 + halfWidth - Math.abs(spot.across());
		DeckSpot free = outAlong < outAcross
			? new DeckSpot(spot.along() + Math.copySign(outAlong, spot.along()), spot.across())
			: new DeckSpot(spot.along(), spot.across() + Math.copySign(outAcross, spot.across()));
		return Optional.of(free.world(hull.position(), hull.yaw(), feet.y() - hull.position().y()));
	}

	private static boolean isWithin(CraftShape shape, DeckSpot spot, double halfWidth) {
		return Math.abs(spot.along()) < shape.length() / 2.0 + halfWidth
			&& Math.abs(spot.across()) < widthAt(shape, spot.along()) / 2 + halfWidth;
	}
}
