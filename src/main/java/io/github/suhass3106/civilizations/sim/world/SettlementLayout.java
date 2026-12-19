package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.world.ShapeBook.Shape;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Kind;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Line;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Function;

final class SettlementLayout {
	private static final String PARK = "park";
	private static final int PARK_SIZE = 16;
	private static final int PARK_BUFFER = 1;
	private static final int MIN_SQUARE_HALF = 12;
	private static final int MIN_INNER = 40;
	private static final int FIELD_SLACK = 3;
	private static final int HOUSE_GAP = 3;
	private static final int SCATTER = 12;
	private static final int NO_LINE = -1;

	record Placed(String definitionId, int level, Shape shape, Area area, int buffer, int line) {
		boolean park() {
			return definitionId.equals(PARK);
		}
	}

	private record Spot(Shape shape, Area area, int line, double score) {
	}

	private final ShapeBook book;
	private final boolean capital;
	private final int half;
	private final SplittableRandom random;
	private final List<Line> lines = new ArrayList<>();
	private final List<Placed> placed = new ArrayList<>();
	private final List<Area> blocked = new ArrayList<>();
	private final List<WallRing.Part> wall = new ArrayList<>();
	private int inner;
	private int fieldsFrom;
	private int squareHalf;

	SettlementLayout(ShapeBook book, boolean capital, int half, int houses, long seed) {
		this.book = book;
		this.capital = capital;
		this.half = half;
		random = new SplittableRandom(seed);
		divideGround();
		placeTownHall(capital ? 3 : houses * SettlementPlanner.BEDS_PER_HOUSE >= 40 ? 2 : 1);
		lines.addAll(StreetGrid.mainStreets(squareHalf, half));
		lines.addAll(StreetGrid.sideStreets(inner, placed.getFirst().area(), random.split()));
		placeNearest(Building.STOREHOUSE);
		if (capital) {
			placeNearest(Building.WAREHOUSE);
			placeStation();
			placeParks();
		}
		placeHouses(houses);
		placeFields(SettlementPlanner.fields(count(Building.HOUSE)));
		trimSideStreets();
	}

	List<Line> lines() {
		return lines;
	}

	List<Placed> placed() {
		return placed;
	}

	List<Area> blocked() {
		return blocked;
	}

	List<WallRing.Part> wall() {
		return wall;
	}

	Area square() {
		return Area.square(squareHalf);
	}

	Area whole() {
		return Area.square(half);
	}

	int count(String definitionId) {
		return (int) placed.stream().filter(p -> p.definitionId().equals(definitionId)).count();
	}

	private void divideGround() {
		if (capital) {
			WallRing ring = new WallRing(book);
			wall.addAll(ring.parts());
			wall.forEach(part -> blocked.add(part.area()));
			inner = ring.insideHalf() - 1;
			fieldsFrom = ring.outsideHalf();
			return;
		}
		Area field = book.first(Building.LARGE_FIELD, 1, CardinalDir.NORTH).bounds();
		int fieldSize = Math.max(field.length(CardinalDir.EAST), field.length(CardinalDir.SOUTH));
		fieldsFrom = half - fieldSize - FIELD_SLACK + 1;
		inner = fieldsFrom - book.buffer(Building.LARGE_FIELD) - 1;
		if (inner < MIN_INNER) {
			throw book.doesNotFit(Building.LARGE_FIELD, 1);
		}
	}

	private void placeTownHall(int level) {
		CardinalDir out = direction();
		CardinalDir side = out.rotate(1);
		Shape shape = book.any(Building.TOWN_HALL, level, out.opposite(), random);
		int width = shape.bounds().length(side);
		boolean right = random.nextBoolean();
		int entrance = right ? shape.entranceOffset(side) : width - 1 - shape.entranceOffset(side);
		int near = StreetGrid.MAIN_HALF + 1;
		int far = near + width - 1;
		squareHalf = Math.max(MIN_SQUARE_HALF, near + entrance);
		Area area = Area.frame(out, squareHalf + 1, squareHalf + shape.bounds().length(out),
			right ? near : -far, right ? far : -near);
		if (!Area.square(inner).contains(area)) {
			throw ShapeBook.doesNotFit(shape);
		}
		place(Building.TOWN_HALL, level, shape, area, NO_LINE);
	}

	private void placeNearest(String definitionId) {
		Spot spot = spots(book.buffer(definitionId), 0, facing -> book.any(definitionId, 1, facing, random)).stream()
			.min(Comparator.comparingDouble(s -> s.area().distanceToCentre()))
			.orElseThrow(() -> book.doesNotFit(definitionId, 1));
		place(definitionId, 1, spot.shape(), spot.area(), spot.line());
	}

	private void placeStation() {
		StationSite station = StationSite.outside(book, direction(), fieldsFrom, half);
		place(Building.TRAIN_STATION, 1, station.shape(), station.area(), NO_LINE);
		blocked.addAll(station.tracks());
		lines.addAll(station.streets());
	}

	private void placeParks() {
		int wanted = 1 + random.nextInt(2);
		Shape ground = new Shape(PARK, 0, new Area(0, 0, PARK_SIZE - 1, PARK_SIZE - 1), 0, 0);
		for (int i = 0; i < wanted; i++) {
			List<Spot> spots = spots(PARK_BUFFER, 0, facing -> ground);
			if (spots.isEmpty()) {
				return;
			}
			Spot spot = spots.get(random.nextInt(spots.size()));
			place(PARK, 1, spot.shape(), spot.area(), spot.line());
			lines.add(parkPath(spot.area(), lines.get(spot.line()).out().rotate(1)));
		}
	}

	private static Line parkPath(Area park, CardinalDir across) {
		CardinalDir side = across.rotate(1);
		int middle = park.from(side) + PARK_SIZE / 2 - 1;
		return new Line(Kind.PARK_PATH, across, park.from(across), park.to(across), middle, middle + 1);
	}

	private void placeHouses(int wanted) {
		int buffer = book.buffer(Building.HOUSE);
		List<Spot> spots = spots(buffer, HOUSE_GAP, facing -> book.any(Building.HOUSE, 1, facing, random));
		spots.sort(Comparator.comparingDouble(Spot::score));
		int houses = 0;
		for (Spot spot : spots) {
			if (houses == wanted) {
				return;
			}
			if (free(spot.area(), buffer)) {
				place(Building.HOUSE, 1, spot.shape(), spot.area(), spot.line());
				houses++;
			}
		}
	}

	private void placeFields(int wanted) {
		List<Spot> spots = new ArrayList<>();
		for (Line line : lines) {
			if (line.kind() == Kind.MAIN) {
				addFieldSpot(spots, line, true);
				addFieldSpot(spots, line, false);
			}
		}
		spots.sort(Comparator.comparingDouble(Spot::score));
		int fields = 0;
		for (Spot spot : spots) {
			if (fields < wanted && free(spot.area(), book.buffer(Building.LARGE_FIELD))) {
				place(Building.LARGE_FIELD, 1, spot.shape(), spot.area(), NO_LINE);
				fields++;
			}
		}
		if (fields < wanted) {
			throw book.doesNotFit(Building.LARGE_FIELD, 1);
		}
	}

	private void addFieldSpot(List<Spot> spots, Line line, boolean right) {
		Shape shape = book.any(Building.LARGE_FIELD, 1, line.towardsStreet(right), random);
		int width = shape.bounds().length(line.out());
		int slack = half - fieldsFrom - width + 1;
		if (slack >= 0) {
			Area area = line.beside(right, fieldsFrom + random.nextInt(slack + 1), width,
				shape.bounds().length(line.out().rotate(1)));
			spots.add(new Spot(shape, area, NO_LINE, random.nextDouble()));
		}
	}

	private List<Spot> spots(int buffer, int gap, Function<CardinalDir, Shape> shapes) {
		List<Spot> spots = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			Kind kind = lines.get(i).kind();
			if (kind == Kind.MAIN || kind == Kind.SIDE) {
				addSpots(spots, i, true, buffer, gap, shapes);
				addSpots(spots, i, false, buffer, gap, shapes);
			}
		}
		return spots;
	}

	private void addSpots(List<Spot> spots, int index, boolean right, int buffer, int gap,
			Function<CardinalDir, Shape> shapes) {
		Line line = lines.get(index);
		int end = Math.min(line.to(), inner);
		int start = line.from();
		while (true) {
			Shape shape = shapes.apply(line.towardsStreet(right));
			int width = shape.bounds().length(line.out());
			if (start + width - 1 > end) {
				return;
			}
			Area area = line.beside(right, start, width, shape.bounds().length(line.out().rotate(1)));
			if (Area.square(inner).contains(area) && free(area, buffer)) {
				spots.add(new Spot(shape, area, index, area.distanceToCentre() + random.nextDouble(SCATTER)));
				start += width + buffer + random.nextInt(gap + 1);
			} else {
				start++;
			}
		}
	}

	private boolean free(Area area, int buffer) {
		return whole().contains(area)
			&& !square().intersects(area)
			&& lines.stream().noneMatch(line -> line.area().intersects(area))
			&& blocked.stream().noneMatch(area::intersects)
			&& placed.stream().noneMatch(p -> p.area().grown(Math.max(buffer, p.buffer())).intersects(area));
	}

	private void place(String definitionId, int level, Shape shape, Area area, int line) {
		int buffer = definitionId.equals(PARK) ? PARK_BUFFER : book.buffer(definitionId);
		placed.add(new Placed(definitionId, level, shape, area, buffer, line));
	}

	private void trimSideStreets() {
		List<Line> kept = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			Line line = lines.get(i);
			int index = i;
			if (line.kind() != Kind.SIDE) {
				kept.add(line);
				continue;
			}
			placed.stream().filter(p -> p.line() == index).mapToInt(p -> p.area().to(line.out())).max().ifPresent(last ->
				kept.add(line.endingAt(Math.min(line.to(),
					Math.max(line.from() + StreetGrid.MIN_SIDE_LENGTH - 1, last + 2)))));
		}
		lines.clear();
		lines.addAll(kept);
	}

	private CardinalDir direction() {
		return CardinalDir.values()[random.nextInt(4)];
	}
}
