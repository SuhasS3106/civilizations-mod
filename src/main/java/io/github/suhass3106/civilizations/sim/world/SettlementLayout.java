package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.world.ShapeBook.Shape;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Kind;
import io.github.suhass3106.civilizations.sim.world.StreetGrid.Line;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.SplittableRandom;
import java.util.function.Function;

final class SettlementLayout {
	private static final String PARK = "park";
	private static final int PARK_SIZE = 16;
	private static final int PARK_BUFFER = 1;
	private static final int VILLAGE_SQUARE_HALF = 8;
	private static final int CAPITAL_SQUARE_HALF = 8;
	private static final int MIN_INNER = 34;
	private static final int MAX_VILLAGE_INNER = 44;
	private static final int MAX_CAPITAL_INNER = 70;
	private static final int MIN_WALL_HALF = 32;
	private static final int WALL_CLEARANCE = 4;
	private static final int HOUSE_GAP = 3;
	private static final int SCATTER = 24;
	private static final int LINE_WEIGHT = 18;
	private static final double CENTRE_WEIGHT = 0.35;
	private static final int FIELD_STAGGER = 6;
	private static final int LAMP_STEP = 10;
	private static final int LAMP_MIN_SPACING = 7;
	private static final int[] LAMP_OFFSETS = {0, 1, -1, 2, -2, 3, -3};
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
	private final int mainHalf;
	private final SplittableRandom random;
	private final List<Line> lines = new ArrayList<>();
	private final List<Placed> placed = new ArrayList<>();
	private final List<Area> blocked = new ArrayList<>();
	private final List<WallRing.Part> wall = new ArrayList<>();
	private final List<Pos> lamps = new ArrayList<>();
	private int inner;
	private int interiorHalf;
	private int fieldsFrom;
	private int squareHalf;
	private double[] lineWeights = new double[0];

	SettlementLayout(ShapeBook book, boolean capital, int half, int houses, long seed) {
		this.book = book;
		this.capital = capital;
		this.half = half;
		this.mainHalf = StreetGrid.mainHalf(capital);
		random = new SplittableRandom(seed);
		divideGround(houses);
		placeTownHall(capital ? 3 : houses * SettlementPlanner.BEDS_PER_HOUSE >= 40 ? 2 : 1);
		placeTownSquare(capital ? 4 : houses * SettlementPlanner.BEDS_PER_HOUSE >= 40 ? 2 : 1);
		lines.addAll(StreetGrid.mainStreets(squareHalf, half, mainHalf));
		lines.addAll(StreetGrid.sideStreets(inner, mainHalf, squareHalf, placed.getFirst().area(), square(), lines,
			random.split()));
		lineWeights = new double[lines.size() + 2];
		for (int i = 0; i < lineWeights.length; i++) {
			lineWeights[i] = random.nextDouble(LINE_WEIGHT);
		}
		placeNearest(Building.STOREHOUSE);
		if (capital) {
			placeNearest(Building.WAREHOUSE);
			placeParks();
		}
		placeHouses(houses);
		trimSideStreets();
		finishRing();
		placeFields(SettlementPlanner.fields(count(Building.HOUSE)));
		trimMainStreets();
		placeLamps();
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

	List<Pos> lamps() {
		return lamps;
	}

	Area square() {
		return Area.square(squareHalf);
	}

	Area whole() {
		return Area.square(half);
	}

	Area interior() {
		return Area.square(interiorHalf);
	}

	int count(String definitionId) {
		return (int) placed.stream().filter(p -> p.definitionId().equals(definitionId)).count();
	}

	private void divideGround(int houses) {
		Area field = book.first(Building.LARGE_FIELD, 1, CardinalDir.NORTH).bounds();
		int fieldSize = Math.max(field.length(CardinalDir.EAST), field.length(CardinalDir.SOUTH));
		int fieldBuffer = book.buffer(Building.LARGE_FIELD);
		int houseSpan = book.templates().templates(Building.HOUSE, 1).stream()
			.map(id -> book.rotated(id, 0).bounds())
			.mapToInt(b -> Math.max(b.length(CardinalDir.EAST), b.length(CardinalDir.SOUTH)))
			.max().orElse(8);
		int extraHouse = Math.max(0, houseSpan - 9) * 3;
		if (capital) {
			int maxInner = Math.min(MAX_CAPITAL_INNER, half - fieldSize - fieldBuffer - WALL_CLEARANCE - 3);
			int target = 44 + houses / 2 + extraHouse;
			inner = Math.clamp(target, Math.min(MIN_INNER, maxInner), Math.max(MIN_INNER, maxInner));
			if (maxInner < MIN_INNER) {
				throw book.doesNotFit(Building.LARGE_FIELD, 1);
			}
			return;
		}
		int maxInner = Math.min(MAX_VILLAGE_INNER, half - fieldSize - fieldBuffer - 1);
		if (maxInner < MIN_INNER) {
			throw book.doesNotFit(Building.LARGE_FIELD, 1);
		}
		int target = 35 + houses / 2 + extraHouse;
		inner = Math.clamp(target, MIN_INNER, maxInner);
	}

	private void finishRing() {
		int fieldBuffer = book.buffer(Building.LARGE_FIELD);
		int used = usedInner();
		if (capital) {
			int wallHalf = Math.max(MIN_WALL_HALF, used + WALL_CLEARANCE);
			WallRing ring = new WallRing(book, wallHalf);
			wall.addAll(ring.parts());
			wall.forEach(part -> blocked.add(part.area()));
			interiorHalf = ring.insideHalf();
			fieldsFrom = ring.outsideHalf() + fieldBuffer;
			return;
		}
		interiorHalf = Math.min(half - 2, used + 2);
		fieldsFrom = used + fieldBuffer + 1;
	}

	private int usedInner() {
		int used = squareHalf;
		for (Placed p : placed) {
			used = Math.max(used, maxAbs(p.area()));
		}
		for (Line line : lines) {
			if (line != null && (line.kind() == Kind.SIDE || line.kind() == Kind.PARK_PATH)) {
				used = Math.max(used, maxAbs(line.area()));
			}
		}
		return used;
	}

	private static int maxAbs(Area area) {
		return Math.max(Math.max(Math.abs(area.minX()), Math.abs(area.maxX())),
			Math.max(Math.abs(area.minZ()), Math.abs(area.maxZ())));
	}

	private void placeTownHall(int level) {
		CardinalDir out = direction();
		CardinalDir side = out.rotate(1);
		Shape shape = book.any(Building.TOWN_HALL, level, out.opposite(), random);
		int width = shape.bounds().length(side);
		boolean right = random.nextBoolean();
		int entrance = right ? shape.entranceOffset(side) : width - 1 - shape.entranceOffset(side);
		int near = mainHalf + 1;
		int far = near + width - 1;
		int minSquare = capital ? CAPITAL_SQUARE_HALF : VILLAGE_SQUARE_HALF;
		squareHalf = Math.max(minSquare, near + entrance);
		Area area = Area.frame(out, squareHalf + 1, squareHalf + shape.bounds().length(out),
			right ? near : -far, right ? far : -near);
		if (!Area.square(inner).contains(area)) {
			throw ShapeBook.doesNotFit(shape);
		}
		place(Building.TOWN_HALL, level, shape, area, NO_LINE);
	}

	private void placeTownSquare(int level) {
		Shape shape = book.first(Building.TOWN_SQUARE, level, CardinalDir.SOUTH);
		int halfX = shape.bounds().length(CardinalDir.EAST) / 2;
		int halfZ = shape.bounds().length(CardinalDir.SOUTH) / 2;
		squareHalf = Math.max(squareHalf, Math.max(halfX, halfZ));
		Area area = new Area(-halfX, -halfZ, halfX, halfZ);
		place(Building.TOWN_SQUARE, level, shape, area, NO_LINE);
	}

	private void placeNearest(String definitionId) {
		Spot spot = spots(book.buffer(definitionId), 0, facing -> book.any(definitionId, 1, facing, random)).stream()
			.min(Comparator.comparingDouble(s -> s.area().distanceToCentre()))
			.orElseThrow(() -> book.doesNotFit(definitionId, 1));
		place(definitionId, 1, spot.shape(), spot.area(), spot.line());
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
			lines.add(parkPath(spot.area(), lines.get(spot.line()).out().rotate(1), spot.line()));
		}
	}

	private static Line parkPath(Area park, CardinalDir across, int parent) {
		CardinalDir side = across.rotate(1);
		int middle = park.from(side) + PARK_SIZE / 2 - 1;
		return new Line(Kind.PARK_PATH, across, park.from(across), park.to(across), middle, middle + 1, parent);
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
		for (int i = 0; i < lines.size(); i++) {
			Line line = lines.get(i);
			if (line != null && line.kind() == Kind.MAIN) {
				addFieldSpot(spots, i, line, true);
				addFieldSpot(spots, i, line, false);
			}
		}
		spots.sort(Comparator.comparingDouble(Spot::score));
		int fields = 0;
		for (Spot spot : spots) {
			if (fields < wanted && free(spot.area(), book.buffer(Building.LARGE_FIELD))) {
				place(Building.LARGE_FIELD, 1, spot.shape(), spot.area(), spot.line());
				fields++;
			}
		}
		if (fields < wanted) {
			throw book.doesNotFit(Building.LARGE_FIELD, 1);
		}
	}

	private void addFieldSpot(List<Spot> spots, int index, Line line, boolean right) {
		Shape shape = book.any(Building.LARGE_FIELD, 1, line.towardsStreet(right), random);
		int width = shape.bounds().length(line.out());
		int slack = half - fieldsFrom - width + 1;
		if (slack >= 0) {
			int offset = random.nextInt(Math.min(slack, FIELD_STAGGER) + 1);
			Area area = line.beside(right, fieldsFrom + offset, width,
				shape.bounds().length(line.out().rotate(1)));
			spots.add(new Spot(shape, area, index, random.nextDouble()));
		}
	}

	private List<Spot> spots(int buffer, int gap, Function<CardinalDir, Shape> shapes) {
		List<Spot> spots = new ArrayList<>();
		for (int i = 0; i < lines.size(); i++) {
			Line line = lines.get(i);
			if (line == null) {
				continue;
			}
			Kind kind = line.kind();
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
		double weight = index < lineWeights.length ? lineWeights[index] : 0;
		while (true) {
			Shape shape = shapes.apply(line.towardsStreet(right));
			int width = shape.bounds().length(line.out());
			if (start + width - 1 > end) {
				return;
			}
			Area area = line.beside(right, start, width, shape.bounds().length(line.out().rotate(1)));
			if (Area.square(inner).contains(area) && free(area, buffer)) {
				double score = CENTRE_WEIGHT * area.distanceToCentre() + weight + random.nextDouble(SCATTER);
				spots.add(new Spot(shape, area, index, score));
				start += width + buffer + random.nextInt(gap + 1);
			} else {
				start++;
			}
		}
	}

	private boolean free(Area area, int buffer) {
		return whole().contains(area)
			&& !square().intersects(area)
			&& lines.stream().filter(Objects::nonNull).noneMatch(line -> line.area().intersects(area))
			&& blocked.stream().noneMatch(b -> b.grown(buffer).intersects(area))
			&& placed.stream().noneMatch(p -> !p.definitionId().equals(Building.TOWN_SQUARE)
				&& p.area().grown(Math.max(buffer, p.buffer())).intersects(area));
	}

	private void place(String definitionId, int level, Shape shape, Area area, int line) {
		int buffer = definitionId.equals(PARK) ? PARK_BUFFER : book.buffer(definitionId);
		placed.add(new Placed(definitionId, level, shape, area, buffer, line));
	}

	private void trimSideStreets() {
		int[] endNeeded = new int[lines.size()];
		java.util.Arrays.fill(endNeeded, -1);
		for (Placed p : placed) {
			if (p.line() >= 0) {
				Line line = lines.get(p.line());
				endNeeded[p.line()] = Math.max(endNeeded[p.line()], p.area().to(line.out()));
			}
		}
		for (int i = lines.size() - 1; i >= 0; i--) {
			Line line = lines.get(i);
			if (line == null || line.kind() == Kind.MAIN) {
				continue;
			}
			if (line.kind() == Kind.PARK_PATH) {
				endNeeded[i] = line.to();
				propagateToParent(line, line, endNeeded);
				continue;
			}
			if (endNeeded[i] < 0) {
				lines.set(i, null);
				continue;
			}
			int trimmedTo = Math.min(line.to(), Math.max(line.from() + 2, endNeeded[i] + 2));
			Line trimmed = line.endingAt(trimmedTo);
			lines.set(i, trimmed);
			propagateToParent(line, trimmed, endNeeded);
		}
	}

	private void trimMainStreets() {
		int[] endNeeded = new int[lines.size()];
		java.util.Arrays.fill(endNeeded, -1);
		for (Placed p : placed) {
			if (p.line() >= 0) {
				Line line = lines.get(p.line());
				if (line != null && line.kind() == Kind.MAIN) {
					endNeeded[p.line()] = Math.max(endNeeded[p.line()], p.area().to(line.out()));
				}
			}
		}
		for (Line line : lines) {
			if (line != null && line.kind() != Kind.MAIN && line.parent() >= 0) {
				Line parent = lines.get(line.parent());
				if (parent != null && parent.kind() == Kind.MAIN) {
					endNeeded[line.parent()] = Math.max(endNeeded[line.parent()], line.area().to(parent.out()));
				}
			}
		}
		for (WallRing.Part part : wall) {
			if (!part.shape().templateId().contains("gate")) {
				continue;
			}
			for (int i = 0; i < lines.size(); i++) {
				Line line = lines.get(i);
				if (line != null && line.kind() == Kind.MAIN && line.area().intersects(part.area())) {
					endNeeded[i] = Math.max(endNeeded[i], part.area().to(line.out()));
				}
			}
		}
		for (int i = 0; i < lines.size(); i++) {
			Line line = lines.get(i);
			if (line == null || line.kind() != Kind.MAIN) {
				continue;
			}
			if (endNeeded[i] < 0) {
				lines.set(i, null);
				continue;
			}
			int trimmedTo = Math.min(line.to(), Math.max(line.from(), endNeeded[i] + 2));
			lines.set(i, line.endingAt(trimmedTo));
		}
		lines.removeIf(Objects::isNull);
	}

	private void propagateToParent(Line original, Line trimmed, int[] endNeeded) {
		int parentIndex = original.parent();
		if (parentIndex >= 0 && lines.get(parentIndex) != null) {
			Line parent = lines.get(parentIndex);
			endNeeded[parentIndex] = Math.max(endNeeded[parentIndex], trimmed.area().to(parent.out()));
		}
	}

	private void placeLamps() {
		boolean right = true;
		for (Line line : lines) {
			if (line.kind() != Kind.MAIN && line.kind() != Kind.SIDE) {
				continue;
			}
			for (int base = line.from() + 2; base <= line.to(); base += LAMP_STEP) {
				tryPlaceLamp(line, base, right);
				right = !right;
			}
		}
	}

	private void tryPlaceLamp(Line line, int base, boolean preferRight) {
		for (boolean side : new boolean[] {preferRight, !preferRight}) {
			for (int delta : LAMP_OFFSETS) {
				int pos = base + delta;
				if (pos < line.from() || pos > line.to()) {
					continue;
				}
				Area spot = line.beside(side, pos, 1, 1);
				int x = spot.minX();
				int z = spot.minZ();
				if (canPlaceLamp(spot, x, z)) {
					lamps.add(new Pos(x, 1, z));
					return;
				}
			}
		}
	}

	private boolean canPlaceLamp(Area spot, int x, int z) {
		return whole().contains(spot)
			&& !square().intersects(spot)
			&& lines.stream().noneMatch(l -> l.area().intersects(spot))
			&& placed.stream().noneMatch(p -> p.area().intersects(spot))
			&& blocked.stream().noneMatch(b -> b.intersects(spot))
			&& lamps.stream().noneMatch(other -> Math.abs(other.x() - x) < LAMP_MIN_SPACING
				&& Math.abs(other.z() - z) < LAMP_MIN_SPACING);
	}

	private CardinalDir direction() {
		return CardinalDir.values()[random.nextInt(4)];
	}
}
