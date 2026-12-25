package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.world.ShapeBook.Shape;
import java.util.ArrayList;
import java.util.List;

final class WallRing {
	static final Style MEDIEVAL = new Style("civilizations:wall/level_1", "civilizations:wall_corner/level_1",
		"civilizations:gate/level_1");

	record Style(String wall, String corner, String gate) {
	}

	record Part(Shape shape, Area area) {
	}

	private final ShapeBook book;
	private final Style style;
	private final int wallHalf;
	private final List<Part> parts = new ArrayList<>();
	private final int cornerFrom;
	private final int cornerTo;

	WallRing(ShapeBook book, int wallHalf) {
		this(book, MEDIEVAL, wallHalf);
	}

	WallRing(ShapeBook book, Style style, int wallHalf) {
		this.book = book;
		this.style = style;
		this.wallHalf = wallHalf;
		int corner = book.rotated(style.corner(), 0).bounds().length(CardinalDir.EAST);
		int depth = book.facing(style.wall(), CardinalDir.SOUTH).bounds().length(CardinalDir.SOUTH);
		cornerFrom = (2 * wallHalf - depth + 1 - (corner - 1)) / 2;
		cornerTo = cornerFrom + corner - 1;
		for (CardinalDir out : CardinalDir.values()) {
			parts.add(new Part(book.rotated(style.corner(),out.ordinal()),
				Area.frame(out, cornerFrom, cornerTo, -cornerTo, -cornerFrom)));
			addSide(out);
		}
	}

	List<Part> parts() {
		return parts;
	}

	int insideHalf() {
		return cornerFrom - 1;
	}

	int outsideHalf() {
		return cornerTo + 1;
	}

	private void addSide(CardinalDir out) {
		Shape gate = book.facing(style.gate(),out.opposite());
		int gateWidth = gate.bounds().length(out.rotate(1));
		int gateFrom = -(gateWidth / 2);
		int gateTo = gateFrom + gateWidth - 1;
		add(gate, out, gateFrom);
		Shape wall = book.facing(style.wall(), out.opposite());
		int width = wall.bounds().length(out.rotate(1));
		if (cornerFrom - 1 - gateTo < width) {
			throw ShapeBook.doesNotFit(wall);
		}
		for (int side = 1 - cornerFrom; side < gateFrom; side += width) {
			add(wall, out, Math.min(side, gateFrom - width));
		}
		for (int side = cornerFrom - width; side > gateTo - width; side -= width) {
			add(wall, out, Math.max(side, gateTo + 1));
		}
	}

	private void add(Shape shape, CardinalDir out, int sideFrom) {
		int depth = shape.bounds().length(out);
		int width = shape.bounds().length(out.rotate(1));
		parts.add(new Part(shape, Area.frame(out, wallHalf - depth + 1, wallHalf, sideFrom, sideFrom + width - 1)));
	}
}
