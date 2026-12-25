package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class SeaRoute {
	public static final int GRID = 16;
	public static final int MOST_CELLS = 40_000;
	private static final int MARGIN = 64;
	private static final int QUARTER = GRID / 4;

	public record Cell(int x, int z) {
		public static Cell of(Pos pos) {
			return new Cell(Math.floorDiv(pos.x(), GRID), Math.floorDiv(pos.z(), GRID));
		}

		private int middleX() {
			return x * GRID + GRID / 2;
		}

		private int middleZ() {
			return z * GRID + GRID / 2;
		}

		private Cell offset(int dx, int dz) {
			return new Cell(x + dx, z + dz);
		}

		private double distance(Cell other) {
			return Math.hypot(x - other.x, z - other.z);
		}
	}

	public record Beach(Pos ship, Pos shore) {
	}

	private record Open(Cell cell, double estimate) {
	}

	private final WorldSampler sampler;
	private final int depth;
	private final Set<Cell> blocked;
	private final Map<Cell, Boolean> water = new HashMap<>();

	private SeaRoute(WorldSampler sampler, int depth, Set<Cell> blocked) {
		this.sampler = sampler;
		this.depth = depth;
		this.blocked = blocked;
	}

	public static Optional<List<Pos>> find(WorldSampler sampler, Pos from, Pos to, int depth) {
		return find(sampler, from, to, depth, Set.of());
	}

	public static Optional<List<Pos>> find(WorldSampler sampler, Pos from, Pos to, int depth, Set<Cell> blocked) {
		SeaRoute route = new SeaRoute(sampler, depth, blocked);
		return route.search(Cell.of(from), Cell.of(to)).map(cells -> route.places(cells, from, to));
	}

	public static Optional<Cell> firstBlocked(List<Pos> route, Predicate<Pos> isSolid) {
		return IntStream.range(1, route.size()).boxed()
			.flatMap(i -> between(route.get(i - 1), route.get(i)))
			.filter(isSolid).map(Cell::of).findFirst();
	}

	public static Optional<Beach> beach(WorldSampler sampler, Pos goal, int depth, int radius) {
		return beaches(sampler, goal, depth, radius, 1).stream().findFirst();
	}

	public static List<Beach> beaches(WorldSampler sampler, Pos goal, int depth, int radius, int most) {
		SeaRoute route = new SeaRoute(sampler, depth, Set.of());
		Cell middle = Cell.of(goal);
		int reach = Math.ceilDiv(radius, GRID);
		return IntStream.rangeClosed(-reach, reach).boxed()
			.flatMap(dx -> IntStream.rangeClosed(-reach, reach).mapToObj(dz -> middle.offset(dx, dz)))
			.filter(cell -> cell.distance(middle) * GRID <= radius)
			.sorted(Comparator.comparingDouble((Cell cell) -> cell.distance(middle))
				.thenComparingInt(Cell::x).thenComparingInt(Cell::z))
			.flatMap(cell -> route.landing(cell, middle).stream())
			.limit(most).toList();
	}

	private static Stream<Pos> between(Pos start, Pos end) {
		int steps = Math.max(1, Math.max(Math.abs(end.x() - start.x()), Math.abs(end.z() - start.z())));
		return IntStream.rangeClosed(0, steps).mapToObj(step -> new Pos(
			start.x() + Math.round((float) (end.x() - start.x()) * step / steps), start.y(),
			start.z() + Math.round((float) (end.z() - start.z()) * step / steps)));
	}

	private Optional<Beach> landing(Cell ship, Cell goal) {
		if (!isWater(ship)) {
			return Optional.empty();
		}
		return Stream.of(ship.offset(1, 0), ship.offset(-1, 0), ship.offset(0, 1), ship.offset(0, -1))
			.filter(this::isLand)
			.min(Comparator.comparingDouble((Cell cell) -> cell.distance(goal))
				.thenComparingInt(Cell::x).thenComparingInt(Cell::z))
			.map(shore -> new Beach(surface(ship), new Pos(shore.middleX(),
				sampler.naturalY(shore.middleX(), shore.middleZ()) + 1, shore.middleZ())));
	}

	private boolean isLand(Cell cell) {
		Land land = sampler.land(cell.middleX(), cell.middleZ());
		return land != Land.OCEAN && land != Land.RIVER;
	}

	private boolean isWater(Cell cell) {
		return !blocked.contains(cell) && water.computeIfAbsent(cell, this::isDeep);
	}

	private boolean isDeep(Cell cell) {
		return isDeep(cell.middleX(), cell.middleZ())
			&& isDeep(cell.middleX() - QUARTER, cell.middleZ()) && isDeep(cell.middleX() + QUARTER, cell.middleZ())
			&& isDeep(cell.middleX(), cell.middleZ() - QUARTER) && isDeep(cell.middleX(), cell.middleZ() + QUARTER);
	}

	private boolean isDeep(int x, int z) {
		Land land = sampler.land(x, z);
		return (land == Land.OCEAN || land == Land.RIVER) && sampler.seaLevel() - sampler.naturalY(x, z) >= depth;
	}

	private Optional<List<Cell>> search(Cell from, Cell to) {
		if (!isWater(from) || !isWater(to)) {
			return Optional.empty();
		}
		Map<Cell, Double> best = new HashMap<>(Map.of(from, 0.0));
		Map<Cell, Cell> parents = new HashMap<>();
		Set<Cell> done = new HashSet<>();
		PriorityQueue<Open> open = new PriorityQueue<>(Comparator.comparingDouble(Open::estimate)
			.thenComparingInt(o -> o.cell.x()).thenComparingInt(o -> o.cell.z()));
		open.add(new Open(from, from.distance(to)));
		while (!open.isEmpty() && done.size() < MOST_CELLS) {
			Cell cell = open.poll().cell;
			if (cell.equals(to)) {
				return Optional.of(way(parents, to));
			}
			if (done.add(cell)) {
				neighbours(cell).filter(next -> !done.contains(next) && isNear(next, from, to)).forEach(next -> {
					double cost = best.get(cell) + cell.distance(next);
					if (cost < best.getOrDefault(next, Double.MAX_VALUE)) {
						best.put(next, cost);
						parents.put(next, cell);
						open.add(new Open(next, cost + next.distance(to)));
					}
				});
			}
		}
		return Optional.empty();
	}

	private Stream<Cell> neighbours(Cell cell) {
		return IntStream.rangeClosed(-1, 1).boxed().flatMap(dx -> IntStream.rangeClosed(-1, 1)
			.filter(dz -> dx != 0 || dz != 0)
			.filter(dz -> isWater(cell.offset(dx, dz)) && isWater(cell.offset(dx, 0)) && isWater(cell.offset(0, dz)))
			.mapToObj(dz -> cell.offset(dx, dz)));
	}

	private static boolean isNear(Cell cell, Cell from, Cell to) {
		return cell.x() >= Math.min(from.x(), to.x()) - MARGIN && cell.x() <= Math.max(from.x(), to.x()) + MARGIN
			&& cell.z() >= Math.min(from.z(), to.z()) - MARGIN && cell.z() <= Math.max(from.z(), to.z()) + MARGIN;
	}

	private static List<Cell> way(Map<Cell, Cell> parents, Cell to) {
		List<Cell> way = new ArrayList<>();
		for (Cell cell = to; cell != null; cell = parents.get(cell)) {
			way.add(cell);
		}
		return way.reversed();
	}

	private List<Pos> places(List<Cell> cells, Pos from, Pos to) {
		List<Pos> places = new ArrayList<>(List.of(atSea(from)));
		cells.stream().skip(1).limit(Math.max(0, cells.size() - 2)).map(this::surface).forEach(places::add);
		places.add(atSea(to));
		return List.copyOf(places);
	}

	private Pos surface(Cell cell) {
		return new Pos(cell.middleX(), sampler.seaLevel(), cell.middleZ());
	}

	private Pos atSea(Pos pos) {
		return new Pos(pos.x(), sampler.seaLevel(), pos.z());
	}
}
