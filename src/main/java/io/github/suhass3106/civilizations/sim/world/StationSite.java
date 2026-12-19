package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.WorldPort;
import io.github.suhass3106.civilizations.sim.world.ShapeBook.Shape;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Kind;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Line;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

record StationSite(Shape shape, Area area, List<Area> tracks, List<Line> streets) {
	private static final int LARGEST_LEVEL = 5;
	private static final int TRACK_MARGIN = 2;
	private static final int STREET_WIDTH = 3;
	private static final int FROM_MAIN_STREET = StreetGrid.MAIN_HALF + 2;

	static StationSite outside(ShapeBook book, CardinalDir out, int ringFrom, int half) {
		CardinalDir side = out.rotate(1);
		Shape shape = book.first(Building.TRAIN_STATION, 1, out);
		Area tracks = tracks(book, shape);
		int trackFrom = tracks.from(out) - TRACK_MARGIN;
		int trackTo = tracks.to(out) + TRACK_MARGIN;
		int outShift = ringFrom - Math.min(trackFrom, shape.bounds().from(out));
		int rightShift = FROM_MAIN_STREET - Math.min(tracks.from(side), shape.bounds().from(side));
		int leftShift = -FROM_MAIN_STREET - Math.max(tracks.to(side), shape.bounds().to(side));
		boolean right = shape.bounds().from(side) + rightShift <= -(shape.bounds().to(side) + leftShift);
		int sideShift = right ? rightShift : leftShift;

		Area area = shape.bounds().shifted(
			out.dx() * outShift + side.dx() * sideShift, out.dz() * outShift + side.dz() * sideShift);
		int streetFrom = Math.max(area.to(out), trackTo + outShift) + 1;
		int streetTo = streetFrom + STREET_WIDTH - 1;
		if (streetTo > half || !Area.square(half).contains(area)) {
			throw ShapeBook.doesNotFit(shape);
		}
		List<Area> throats = new ArrayList<>();
		addThroat(throats, out, trackFrom + outShift, trackTo + outShift,
			tracks.from(side) + sideShift, area.from(side) - 1);
		addThroat(throats, out, trackFrom + outShift, trackTo + outShift,
			area.to(side) + 1, tracks.to(side) + sideShift);
		int entrance = area.from(side) + shape.entranceOffset(side);
		return new StationSite(shape, area, throats,
			streets(out, right, area.to(out) + 1, streetFrom, streetTo, entrance));
	}

	private static Area tracks(ShapeBook book, Shape shape) {
		String largest = book.templates().templates(Building.TRAIN_STATION, LARGEST_LEVEL).getFirst();
		List<WorldPort> largestPorts = ports(book, largest, shape.rotation());
		if (largestPorts.isEmpty()) {
			return shape.bounds();
		}
		return Stream.of(
				StationGeometry.junctions(largestPorts).stream().map(junction -> junction.position()),
				largestPorts.stream().map(WorldPort::position),
				ports(book, shape.templateId(), shape.rotation()).stream().map(WorldPort::position))
			.flatMap(positions -> positions)
			.map(StationSite::column)
			.reduce((a, b) -> new Area(Math.min(a.minX(), b.minX()), Math.min(a.minZ(), b.minZ()),
				Math.max(a.maxX(), b.maxX()), Math.max(a.maxZ(), b.maxZ())))
			.orElseThrow();
	}

	private static List<WorldPort> ports(ShapeBook book, String templateId, int rotation) {
		return StationGeometry.worldPorts(book.templates().get(templateId, rotation).trackPorts(), new Pos(0, 0, 0));
	}

	private static Area column(Vec3d position) {
		int x = (int) Math.floor(position.x());
		int z = (int) Math.floor(position.z());
		return new Area(x, z, x, z);
	}

	private static void addThroat(List<Area> throats, CardinalDir out, int outFrom, int outTo, int sideFrom, int sideTo) {
		if (sideFrom <= sideTo) {
			throats.add(Area.frame(out, outFrom, outTo, sideFrom, sideTo));
		}
	}

	private static List<Line> streets(CardinalDir out, boolean right, int frontFrom, int streetFrom, int streetTo,
			int entrance) {
		List<Line> lines = new ArrayList<>();
		CardinalDir along = out.rotate(right ? 1 : 3);
		lines.add(new Line(Kind.ACCESS, along, StreetGrid.MAIN_HALF + 1, Math.abs(entrance) + 1,
			right ? -streetTo : streetFrom, right ? -streetFrom : streetTo));
		if (frontFrom < streetFrom) {
			lines.add(new Line(Kind.ACCESS, out, frontFrom, streetFrom - 1, entrance - 1, entrance + 1));
		}
		return lines;
	}
}
