package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.MarchCosts.Cell;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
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

public final class MarchRoute {
	public static final String NO_LAND_ROUTE = "no_land_route";
	public static final int MOST_CELLS = 40_000;
	private static final int MARGIN = 64;

	private record Open(Cell cell, double estimate) {
	}

	private final WorldSampler sampler;
	private final MarchCosts costs;
	private final Cell from;
	private final Cell to;
	private final Map<Cell, Double> speeds = new HashMap<>();

	private MarchRoute(WorldSampler sampler, MarchCosts costs, Vec3d from, Vec3d to) {
		this.sampler = sampler;
		this.costs = costs;
		this.from = cell(from);
		this.to = cell(to);
	}

	private static Cell cell(Vec3d place) {
		return Cell.of((int) Math.floor(place.x()), (int) Math.floor(place.z()));
	}

	public static Optional<March> find(WorldSampler sampler, MarchCosts costs, Vec3d from, Vec3d to) {
		MarchRoute route = new MarchRoute(sampler, costs, from, to);
		return route.search().map(cells -> route.march(cells, from, to));
	}

	private Optional<List<Cell>> search() {
		if (speed(to) <= MarchCosts.NO_WAY) {
			return Optional.empty();
		}
		Map<Cell, Double> best = new HashMap<>(Map.of(from, 0.0));
		Map<Cell, Cell> parents = new HashMap<>();
		Set<Cell> done = new HashSet<>();
		PriorityQueue<Open> open = new PriorityQueue<>(Comparator.comparingDouble(Open::estimate)
			.thenComparingInt(o -> o.cell.x()).thenComparingInt(o -> o.cell.z()));
		open.add(new Open(from, estimate(from)));
		while (!open.isEmpty() && done.size() < MOST_CELLS) {
			Cell cell = open.poll().cell;
			if (cell.equals(to)) {
				return Optional.of(way(parents));
			}
			if (!done.add(cell)) {
				continue;
			}
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					Cell next = new Cell(cell.x() + dx, cell.z() + dz);
					if (done.contains(next) || !isNear(next) || !isOpen(cell, dx, dz)) {
						continue;
					}
					double cost = best.get(cell) + Math.hypot(dx, dz) * (0.5 / walkable(cell) + 0.5 / speed(next));
					if (cost < best.getOrDefault(next, Double.MAX_VALUE)) {
						best.put(next, cost);
						parents.put(next, cell);
						open.add(new Open(next, cost + estimate(next)));
					}
				}
			}
		}
		return Optional.empty();
	}

	private boolean isOpen(Cell cell, int dx, int dz) {
		return speed(new Cell(cell.x() + dx, cell.z() + dz)) > MarchCosts.NO_WAY
			&& speed(new Cell(cell.x() + dx, cell.z())) > MarchCosts.NO_WAY
			&& speed(new Cell(cell.x(), cell.z() + dz)) > MarchCosts.NO_WAY;
	}

	private boolean isNear(Cell cell) {
		return cell.x() >= Math.min(from.x(), to.x()) - MARGIN && cell.x() <= Math.max(from.x(), to.x()) + MARGIN
			&& cell.z() >= Math.min(from.z(), to.z()) - MARGIN && cell.z() <= Math.max(from.z(), to.z()) + MARGIN;
	}

	private double estimate(Cell cell) {
		return Math.hypot(cell.x() - to.x(), cell.z() - to.z()) / MarchCosts.ROAD;
	}

	private double speed(Cell cell) {
		if (cell.equals(from)) {
			return walkable(cell);
		}
		return speeds.computeIfAbsent(cell, c -> costs.speed(c, sampler.land(c.middleX(), c.middleZ())));
	}

	private double walkable(Cell cell) {
		double speed = speeds.computeIfAbsent(cell, c -> costs.speed(c, sampler.land(c.middleX(), c.middleZ())));
		return speed > MarchCosts.NO_WAY ? speed : MarchCosts.FORD;
	}

	private List<Cell> way(Map<Cell, Cell> parents) {
		List<Cell> way = new ArrayList<>();
		for (Cell cell = to; cell != null; cell = parents.get(cell)) {
			way.add(cell);
		}
		return way.reversed();
	}

	private March march(List<Cell> cells, Vec3d start, Vec3d end) {
		List<Leg> legs = new ArrayList<>();
		for (int i = 1; i < cells.size() - 1; i++) {
			Cell cell = cells.get(i);
			Vec3d place = new Vec3d(cell.middleX(), sampler.naturalY(cell.middleX(), cell.middleZ()) + 1, cell.middleZ());
			legs.add(new Leg(place, walkable(cell)));
		}
		legs.add(new Leg(end, walkable(to)));
		return new March(start, legs, 0);
	}
}
