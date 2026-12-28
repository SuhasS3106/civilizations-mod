package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.HighParts.Part;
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
	private static final double DECK_BOW = 6;
	private static final double DECK_BOW_WIDTH = 0.7;
	private static final double STEP = 0.6;
	private static final double TOUCHES = 0.1;
	private static final double PERSON_HALF_WIDTH = 0.35;
	private static final double PERSON_HEIGHT = 1.8;
	private static final double SEARCH_STEP = 0.5;

	public record Box(Vec3d low, Vec3d high) {
	}

	private record Grid(CraftMotion hull, DeckSpot here, double reach, List<Box> boxes) {
		private void add(Part block, boolean isTheHull, CraftShape shape) {
			double length = block.front() - block.back();
			double width = block.right() - block.left();
			int rows = (int) Math.ceil(length / CELL);
			int columns = (int) Math.ceil(width / CELL);
			double deep = length / rows;
			double wide = width / columns;
			double sin = Math.abs(Math.sin(Math.toRadians(hull.yaw())));
			double cos = Math.abs(Math.cos(Math.toRadians(hull.yaw())));
			Vec3d half = new Vec3d((sin * deep + cos * wide) / 2, 0, (cos * deep + sin * wide) / 2);
			for (int row = 0; row < rows; row++) {
				double along = block.back() + deep * (row + 0.5);
				if (Math.abs(along - here.along()) > reach + deep) {
					continue;
				}
				double narrow = isTheHull ? widthAt(shape, along) / 2 : Double.MAX_VALUE;
				for (int column = 0; column < columns; column++) {
					double across = block.left() + wide * (column + 0.5);
					if (Math.abs(across - here.across()) <= reach + wide && Math.abs(across) <= narrow) {
						Vec3d middle = new DeckSpot(along, across).world(hull.position(), hull.yaw(), 0);
						boxes.add(new Box(middle.subtract(half).add(new Vec3d(0, block.bottom(), 0)),
							middle.add(half).add(new Vec3d(0, block.top(), 0))));
					}
				}
			}
		}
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
		if (shape.deck().isPresent()) {
			return width(shape) * (along > shape.length() / 2.0 - DECK_BOW ? DECK_BOW_WIDTH : 1);
		}
		double part = Math.abs(along) / (shape.length() / 2.0);
		if (shape.kind() != CraftKind.HULL || part <= BOW_FROM) {
			return width(shape);
		}
		double toTheBow = Math.min(1, (part - BOW_FROM) / (1 - BOW_FROM));
		return width(shape) * (1 - toTheBow * (1 - BOW_WIDTH));
	}

	private static Part hullOf(CraftShape shape) {
		double length = shape.length() / 2.0;
		double width = width(shape) / 2;
		return new Part(-length, length, -width, width, bottom(shape), top(shape));
	}

	private static List<Part> highParts(CraftShape shape) {
		return HighParts.of(shape.model());
	}

	public static List<Box> near(CraftShape shape, CraftMotion hull, Vec3d place, double reach) {
		Grid grid = new Grid(hull, DeckSpot.at(place, hull.position(), hull.yaw()), reach, new ArrayList<>());
		grid.add(hullOf(shape), true, shape);
		highParts(shape).forEach(part -> grid.add(part, false, shape));
		return grid.boxes();
	}

	public static boolean standsOn(CraftShape shape, CraftMotion hull, Vec3d feet, double halfWidth) {
		double height = feet.y() - hull.position().y();
		DeckSpot spot = DeckSpot.at(feet, hull.position(), hull.yaw());
		return touches(height, top(shape)) && isWithin(shape, spot, halfWidth)
			|| highParts(shape).stream().anyMatch(part -> touches(height, part.top()) && part.isAt(spot, halfWidth));
	}

	private static boolean touches(double height, double surface) {
		return Math.abs(height - surface) <= TOUCHES;
	}

	public static Vec3d carried(CraftShape shape, CraftMotion before, CraftMotion after, Vec3d feet) {
		return DeckSpot.at(feet, before.position(), before.yaw())
			.world(after.position(), after.yaw(), nearestSurface(shape, feet.y() - before.position().y()));
	}

	private static double nearestSurface(CraftShape shape, double height) {
		double nearest = top(shape);
		for (Part part : highParts(shape)) {
			if (Math.abs(part.top() - height) < Math.abs(nearest - height)) {
				nearest = part.top();
			}
		}
		return nearest;
	}

	public static Optional<Vec3d> pushedOut(CraftShape shape, CraftMotion hull, Vec3d feet, double halfWidth,
			double height) {
		DeckSpot spot = DeckSpot.at(feet, hull.position(), hull.yaw());
		double low = feet.y() - hull.position().y();
		Part body = hullOf(shape);
		if (body.isBetween(low, low + height) && isWithin(shape, spot, halfWidth)) {
			return Optional.of(outOf(body, widthAt(shape, spot.along()) / 2, spot, low, halfWidth)
				.world(hull, feet));
		}
		return highParts(shape).stream().filter(part -> part.isBetween(low, low + height) && part.isAt(spot, halfWidth))
			.findFirst().map(part -> outOf(part, part.right(), spot, low, halfWidth).world(hull, feet));
	}

	private record Exit(DeckSpot spot, double height, boolean isUp) {
		private Vec3d world(CraftMotion hull, Vec3d feet) {
			double y = hull.position().y() + height;
			return isUp ? new Vec3d(feet.x(), y, feet.z()) : spot.world(hull.position(), hull.yaw(), height);
		}
	}

	private static Exit outOf(Part block, double rightSide, DeckSpot spot, double low, double halfWidth) {
		if (block.top() - low <= STEP) {
			return new Exit(spot, block.top(), true);
		}
		double leftSide = block.left() + block.right() - rightSide;
		double middleAlong = (block.back() + block.front()) / 2;
		double middleAcross = (leftSide + rightSide) / 2;
		double along = spot.along() < middleAlong ? block.back() - halfWidth : block.front() + halfWidth;
		double across = spot.across() < middleAcross ? leftSide - halfWidth : rightSide + halfWidth;
		DeckSpot free = Math.abs(along - spot.along()) < Math.abs(across - spot.across())
			? new DeckSpot(along, spot.across())
			: new DeckSpot(spot.along(), across);
		return new Exit(free, low, false);
	}

	public static DeckSpot walked(CraftShape shape, DeckSpot from, DeckSpot to) {
		if (!isBlocked(shape, to) || isBlocked(shape, from)) {
			return to;
		}
		DeckSpot onlyAlong = new DeckSpot(to.along(), from.across());
		DeckSpot onlyAcross = new DeckSpot(from.along(), to.across());
		if (!isBlocked(shape, onlyAlong)) {
			return onlyAlong;
		}
		return isBlocked(shape, onlyAcross) ? from : onlyAcross;
	}

	public static DeckSpot freeSpot(CraftShape shape, DeckSpot wanted) {
		DeckSpot start = wanted.inside(shape.length(), shape.width());
		if (!isBlocked(shape, start)) {
			return start;
		}
		DeckSpot nearest = start;
		double least = Double.MAX_VALUE;
		double end = shape.length() / 2.0 - SEARCH_STEP;
		for (double along = -end; along <= end; along += SEARCH_STEP) {
			double side = widthAt(shape, along) / 2 - SEARCH_STEP;
			for (double across = -side; across <= side; across += SEARCH_STEP) {
				DeckSpot spot = new DeckSpot(along, across);
				if (spot.distance(start) < least && !isBlocked(shape, spot)) {
					least = spot.distance(start);
					nearest = spot;
				}
			}
		}
		return nearest;
	}

	private static boolean isBlocked(CraftShape shape, DeckSpot spot) {
		double feet = top(shape) + STEP;
		double head = top(shape) + PERSON_HEIGHT;
		return highParts(shape).stream()
			.anyMatch(part -> part.isBetween(feet, head) && part.isAt(spot, PERSON_HALF_WIDTH));
	}

	private static boolean isWithin(CraftShape shape, DeckSpot spot, double halfWidth) {
		return Math.abs(spot.along()) < shape.length() / 2.0 + halfWidth
			&& Math.abs(spot.across()) < widthAt(shape, spot.along()) / 2 + halfWidth;
	}
}
