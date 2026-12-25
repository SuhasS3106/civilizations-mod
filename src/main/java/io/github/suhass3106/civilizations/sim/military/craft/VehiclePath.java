package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public final class VehiclePath {
	public static final double CELL = 2;
	private static final int MOST_CELLS = 2500;
	private static final double ROOM = 1;
	private static final double NARROW_COST = 2;
	private static final double DIAGONAL = Math.sqrt(2);

	public record Profile(double width, double slope, double waterDepth) {
	}

	public record Route(List<Vec3d> points, boolean complete) {
		public Route {
			points = List.copyOf(points);
		}
	}

	private record Cell(int x, int z) {
		private static Cell of(Vec3d place) {
			return new Cell((int) Math.floor(place.x() / CELL), (int) Math.floor(place.z() / CELL));
		}

		private double middleX() {
			return (x + 0.5) * CELL;
		}

		private double middleZ() {
			return (z + 0.5) * CELL;
		}

		private double distance(Cell other) {
			return Math.hypot(x - other.x, z - other.z);
		}
	}

	private record Visit(Cell cell, double estimate) {
	}

	private final MotionGround ground;
	private final Profile profile;
	private final List<Vec3d> taken;
	private final Map<Cell, Double> costs = new HashMap<>();
	private final Map<Cell, Boolean> roughBlocks = new HashMap<>();

	private VehiclePath(MotionGround ground, Profile profile, List<Vec3d> taken) {
		this.ground = ground;
		this.profile = profile;
		this.taken = taken;
	}

	public static Route find(MotionGround ground, Vec3d from, Vec3d to, Profile profile, List<Vec3d> taken) {
		return new VehiclePath(ground, profile, taken).search(from, to);
	}

	private Route search(Vec3d from, Vec3d to) {
		Cell start = Cell.of(from);
		Cell goal = Cell.of(to);
		Map<Cell, Double> spent = new HashMap<>(Map.of(start, 0.0));
		Map<Cell, Cell> before = new HashMap<>();
		PriorityQueue<Visit> open = new PriorityQueue<>(Comparator.comparingDouble(Visit::estimate)
			.thenComparingInt(visit -> visit.cell().x()).thenComparingInt(visit -> visit.cell().z()));
		open.add(new Visit(start, start.distance(goal)));
		Cell nearest = start;
		for (int visited = 0; !open.isEmpty() && visited < MOST_CELLS; visited++) {
			Cell cell = open.poll().cell();
			nearest = cell.distance(goal) < nearest.distance(goal) ? cell : nearest;
			if (cell.equals(goal)) {
				break;
			}
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					Cell next = new Cell(cell.x() + dx, cell.z() + dz);
					double way = spent.get(cell) + (dx != 0 && dz != 0 ? DIAGONAL : 1) * cost(next);
					if (way < spent.getOrDefault(next, Double.POSITIVE_INFINITY)) {
						spent.put(next, way);
						before.put(next, cell);
						open.add(new Visit(next, way + next.distance(goal)));
					}
				}
			}
		}
		return route(nearest, before, to, nearest.equals(goal));
	}

	private Route route(Cell last, Map<Cell, Cell> before, Vec3d to, boolean complete) {
		List<Vec3d> points = new ArrayList<>();
		for (Cell cell = last; before.containsKey(cell); cell = before.get(cell)) {
			points.addFirst(new Vec3d(cell.middleX(), ground.height(cell.middleX(), cell.middleZ()), cell.middleZ()));
		}
		if (complete) {
			if (!points.isEmpty()) {
				points.removeLast();
			}
			points.add(to);
		}
		return new Route(points, complete);
	}

	private double cost(Cell cell) {
		Double known = costs.get(cell);
		if (known == null) {
			known = measure(cell);
			costs.put(cell, known);
		}
		return known;
	}

	private double measure(Cell cell) {
		double half = profile.width() / 2;
		boolean isTaken = taken.stream()
			.anyMatch(other -> Math.hypot(other.x() - cell.middleX(), other.z() - cell.middleZ()) < profile.width() + ROOM);
		if (isTaken || isRough(cell, half)) {
			return Double.POSITIVE_INFINITY;
		}
		return isRough(cell, half + ROOM) ? NARROW_COST : 1;
	}

	private boolean isRough(Cell cell, double reach) {
		int lastX = (int) Math.ceil(cell.middleX() + reach) - 1;
		int lastZ = (int) Math.ceil(cell.middleZ() + reach) - 1;
		for (int x = (int) Math.floor(cell.middleX() - reach); x <= lastX; x++) {
			for (int z = (int) Math.floor(cell.middleZ() - reach); z <= lastZ; z++) {
				if (roughBlocks.computeIfAbsent(new Cell(x, z), this::isRoughBlock)) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean isRoughBlock(Cell block) {
		double x = block.x() + 0.5;
		double z = block.z() + 0.5;
		double height = ground.height(x, z);
		return ground.waterDepth(x, z) > profile.waterDepth()
			|| height - ground.height(x + 1, z) > profile.slope() || height - ground.height(x - 1, z) > profile.slope()
			|| height - ground.height(x, z + 1) > profile.slope() || height - ground.height(x, z - 1) > profile.slope();
	}
}
