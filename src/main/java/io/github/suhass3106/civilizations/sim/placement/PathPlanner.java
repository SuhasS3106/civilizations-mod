package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.placement.PathGround.Column;
import io.github.suhass3106.civilizations.sim.placement.PathGround.Kind;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;

public final class PathPlanner {
	public static final int MAX_CHANGE = 2;
	public static final int MAX_SIDE_CHANGE = 3;
	public static final int MAX_FORD_DEPTH = 3;
	public static final int MAX_FORD_LENGTH = 12;
	public static final int MAX_LENGTH = 320;
	public static final int MAX_STEPS = 40_000;
	private static final int DETOUR = 48;
	private static final int LARGEST_SIDE = 1024;
	private static final int ENTRANCE_TO_MIDDLE = 2;
	private static final int ANY_DIRECTION = -1;
	private static final double CLIMB_COST = 3;
	private static final double EARTH_COST = 1;
	private static final double FORD_COST = 1;
	private static final double CORNER_COST = 8;
	private static final int[] DX = {0, 1, 0, -1};
	private static final int[] DZ = {-1, 0, 1, 0};

	private record Step(int x, int z, int y, int direction, int ford, int corners, int length, double cost,
			Step previous) {
	}

	private record Branch(Step corner, int direction, double leastCost) {
	}

	private record Waiting(Step step, int leastCorners, double leastCost) {
	}

	private record Square(boolean blocked, int lowest, int highest, int water) {
		static final Square BLOCKED = new Square(true, 0, 0, 0);
	}

	private record Nearest(int y, int squared) {
	}

	private final PathGround ground;
	private final Map<Long, Integer> roads = new HashMap<>();
	private final Map<Integer, TreeSet<Integer>> roadsByX = new HashMap<>();
	private final Map<Integer, TreeSet<Integer>> roadsByZ = new HashMap<>();
	private Column[] columns;
	private Square[] squares;
	private int west;
	private int east;
	private int north;
	private int south;
	private int minX = Integer.MAX_VALUE;
	private int maxX = Integer.MIN_VALUE;
	private int minZ = Integer.MAX_VALUE;
	private int maxZ = Integer.MIN_VALUE;

	private PathPlanner(Set<Pos> network, PathGround ground) {
		this.ground = ground;
		for (Pos road : network) {
			roads.put(key(road.x(), road.z()), road.y());
			roadsByX.computeIfAbsent(road.x(), ignored -> new TreeSet<>()).add(road.z());
			roadsByZ.computeIfAbsent(road.z(), ignored -> new TreeSet<>()).add(road.x());
			minX = Math.min(minX, road.x());
			maxX = Math.max(maxX, road.x());
			minZ = Math.min(minZ, road.z());
			maxZ = Math.max(maxZ, road.z());
		}
	}

	public static Optional<PathPlan> plan(Pos entrance, Pos outward, Set<Pos> network, PathGround ground) {
		if (network.isEmpty()) {
			return Optional.empty();
		}
		return new PathPlanner(network, ground).plan(entrance, outward);
	}

	private Optional<PathPlan> plan(Pos entrance, Pos outward) {
		int x = entrance.x() + outward.x() * ENTRANCE_TO_MIDDLE;
		int z = entrance.z() + outward.z() * ENTRANCE_TO_MIDDLE;
		int y = entrance.y() - 1;
		if (!setSearchedArea(x, z) || !fits(x, z, y)) {
			return Optional.empty();
		}
		Step start = new Step(x, z, y, ANY_DIRECTION, 0, 0, 1, 0, null);
		if (joins(start)) {
			return Optional.of(finish(start));
		}
		return oneCornerAtMost(start).or(() -> fewestCorners(start)).map(this::finish);
	}

	private boolean setSearchedArea(int x, int z) {
		west = Math.min(minX, x) - DETOUR;
		east = Math.max(maxX, x) + DETOUR;
		north = Math.min(minZ, z) - DETOUR;
		south = Math.max(maxZ, z) + DETOUR;
		if (east - west > LARGEST_SIDE || south - north > LARGEST_SIDE) {
			return false;
		}
		int cells = columnsInARow() * (south - north + 1 + 2 * PathPlan.HALF_WIDTH);
		columns = new Column[cells];
		squares = new Square[cells];
		return true;
	}

	private int columnsInARow() {
		return east - west + 1 + 2 * PathPlan.HALF_WIDTH;
	}

	private int cell(int x, int z) {
		return (z - north + PathPlan.HALF_WIDTH) * columnsInARow() + x - west + PathPlan.HALF_WIDTH;
	}

	private boolean isSearched(int x, int z) {
		return x >= west && x <= east && z >= north && z <= south;
	}

	private Optional<Step> oneCornerAtMost(Step start) {
		Optional<Step> best = Optional.empty();
		List<Branch> branches = new ArrayList<>();
		for (int direction = 0; direction < DX.length; direction++) {
			Step step = advance(start, direction);
			while (step != null) {
				if (joins(step)) {
					best = cheaper(best, step);
					break;
				}
				addBranch(branches, step, (direction + 1) % DX.length);
				addBranch(branches, step, (direction + 3) % DX.length);
				step = leavesTheTown(step) ? null : advance(step, direction);
			}
		}
		branches.sort(Comparator.comparingDouble(Branch::leastCost));
		for (Branch branch : branches) {
			if (best.isPresent() && branch.leastCost() >= best.get().cost()) {
				break;
			}
			Optional<Step> joined = follow(branch.corner(), branch.direction());
			if (joined.isPresent()) {
				best = cheaper(best, joined.get());
			}
		}
		return best;
	}

	private static Optional<Step> cheaper(Optional<Step> best, Step other) {
		return best.isPresent() && best.get().cost() <= other.cost() ? best : Optional.of(other);
	}

	private void addBranch(List<Branch> branches, Step corner, int direction) {
		TreeSet<Integer> line = DX[direction] == 0 ? roadsByX.get(corner.x()) : roadsByZ.get(corner.z());
		if (line == null) {
			return;
		}
		int from = DX[direction] == 0 ? corner.z() : corner.x();
		Integer road = DX[direction] + DZ[direction] > 0 ? line.higher(from) : line.lower(from);
		if (road != null) {
			branches.add(new Branch(corner, direction, corner.cost() + CORNER_COST + Math.abs(road - from) - 1));
		}
	}

	private Optional<Step> follow(Step from, int direction) {
		Step step = advance(from, direction);
		while (step != null && !joins(step)) {
			step = leavesTheTown(step) ? null : advance(step, direction);
		}
		return Optional.ofNullable(step);
	}

	private boolean leavesTheTown(Step step) {
		return switch (step.direction()) {
			case 0 -> step.z() < minZ;
			case 1 -> step.x() > maxX;
			case 2 -> step.z() > maxZ;
			default -> step.x() < minX;
		};
	}

	private Optional<Step> fewestCorners(Step start) {
		PriorityQueue<Waiting> queue = new PriorityQueue<>(
			Comparator.comparingInt(Waiting::leastCorners).thenComparingDouble(Waiting::leastCost));
		BitSet done = new BitSet(DX.length * columns.length);
		queue.add(new Waiting(start, 0, 0));
		int steps = 0;
		while (!queue.isEmpty() && steps < MAX_STEPS) {
			Step step = queue.poll().step();
			if (step.previous() != null && isDone(done, step)) {
				continue;
			}
			steps++;
			if (joins(step)) {
				return Optional.of(step);
			}
			for (int direction = 0; direction < DX.length; direction++) {
				boolean back = step.direction() != ANY_DIRECTION && direction == (step.direction() + 2) % DX.length;
				Step next = back ? null : advance(step, direction);
				if (next != null && !done.get(DX.length * cell(next.x(), next.z()) + direction)) {
					int corners = leastCornersToTheTown(next);
					queue.add(new Waiting(next, next.corners() + corners,
						next.cost() + CORNER_COST * corners + distanceToTheTown(next)));
				}
			}
		}
		return Optional.empty();
	}

	private boolean isDone(BitSet done, Step step) {
		int state = DX.length * cell(step.x(), step.z()) + step.direction();
		boolean before = done.get(state);
		done.set(state);
		return before;
	}

	private int leastCornersToTheTown(Step step) {
		boolean besideX = step.x() >= minX - 1 && step.x() <= maxX + 1;
		boolean besideZ = step.z() >= minZ - 1 && step.z() <= maxZ + 1;
		if (besideX && besideZ) {
			return 0;
		}
		boolean alongZ = DX[step.direction()] == 0;
		boolean ahead = switch (step.direction()) {
			case 0 -> step.z() > maxZ;
			case 1 -> step.x() < minX;
			case 2 -> step.z() < minZ;
			default -> step.x() > maxX;
		};
		if (ahead) {
			return (alongZ ? besideX : besideZ) ? 0 : 1;
		}
		return (alongZ ? besideZ : besideX) ? 1 : 2;
	}

	private int distanceToTheTown(Step step) {
		return Math.max(0, Math.max(minX - step.x(), step.x() - maxX))
			+ Math.max(0, Math.max(minZ - step.z(), step.z() - maxZ));
	}

	private Step advance(Step from, int direction) {
		int x = from.x() + DX[direction];
		int z = from.z() + DZ[direction];
		if (from.length() >= MAX_LENGTH || !isSearched(x, z) || square(x, z).blocked()) {
			return null;
		}
		Column column = column(x, z);
		int y = Math.clamp(column.y(), from.y() - 1, from.y() + 1);
		boolean wet = column.kind() == Kind.WATER;
		int ford = wet ? from.ford() + 1 : 0;
		if (ford > MAX_FORD_LENGTH || !fits(x, z, y)) {
			return null;
		}
		boolean corner = from.direction() != ANY_DIRECTION && from.direction() != direction;
		double cost = from.cost() + 1 + CLIMB_COST * Math.abs(y - from.y()) + EARTH_COST * Math.abs(y - column.y())
			+ (wet ? FORD_COST : 0) + (corner ? CORNER_COST : 0);
		return new Step(x, z, y, direction, ford, from.corners() + (corner ? 1 : 0), from.length() + 1, cost, from);
	}

	private boolean fits(int x, int z, int y) {
		Square square = square(x, z);
		return !square.blocked() && y >= square.water() && Math.abs(y - column(x, z).y()) <= MAX_CHANGE
			&& y - square.lowest() <= MAX_SIDE_CHANGE && square.highest() - y <= MAX_SIDE_CHANGE;
	}

	private Square square(int x, int z) {
		int cell = cell(x, z);
		if (squares[cell] == null) {
			squares[cell] = readSquare(x, z);
		}
		return squares[cell];
	}

	private Square readSquare(int x, int z) {
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		int water = Integer.MIN_VALUE;
		for (int dx = -PathPlan.HALF_WIDTH; dx <= PathPlan.HALF_WIDTH; dx++) {
			for (int dz = -PathPlan.HALF_WIDTH; dz <= PathPlan.HALF_WIDTH; dz++) {
				Column column = column(x + dx, z + dz);
				if (column.kind() == Kind.BLOCKED || column.depth() > MAX_FORD_DEPTH) {
					return Square.BLOCKED;
				}
				lowest = Math.min(lowest, column.y());
				highest = Math.max(highest, column.y());
				if (column.kind() == Kind.WATER) {
					water = Math.max(water, column.y());
				}
			}
		}
		return new Square(false, lowest, highest, water);
	}

	private Column column(int x, int z) {
		int cell = cell(x, z);
		if (columns[cell] == null) {
			Integer road = roads.get(key(x, z));
			columns[cell] = road == null ? ground.at(x, z) : Column.land(road);
		}
		return columns[cell];
	}

	private boolean joins(Step step) {
		return isRoad(step.x(), step.z(), step.y()) || isRoad(step.x() + 1, step.z(), step.y())
			|| isRoad(step.x() - 1, step.z(), step.y()) || isRoad(step.x(), step.z() + 1, step.y())
			|| isRoad(step.x(), step.z() - 1, step.y());
	}

	private boolean isRoad(int x, int z, int y) {
		Integer road = roads.get(key(x, z));
		return road != null && Math.abs(road - y) <= 1;
	}

	private PathPlan finish(Step end) {
		List<Pos> line = new ArrayList<>();
		for (Step step = end; step != null; step = step.previous()) {
			line.add(new Pos(step.x(), step.y(), step.z()));
		}
		List<Pos> fromTheEntrance = line.reversed();
		Map<Pos, Nearest> nearest = new HashMap<>();
		for (Pos middle : fromTheEntrance) {
			for (int dx = -PathPlan.HALF_WIDTH; dx <= PathPlan.HALF_WIDTH; dx++) {
				for (int dz = -PathPlan.HALF_WIDTH; dz <= PathPlan.HALF_WIDTH; dz++) {
					if (!roads.containsKey(key(middle.x() + dx, middle.z() + dz))) {
						nearest.merge(new Pos(middle.x() + dx, 0, middle.z() + dz),
							new Nearest(middle.y(), dx * dx + dz * dz),
							(old, next) -> next.squared() < old.squared() ? next : old);
					}
				}
			}
		}
		Set<Pos> blocks = new HashSet<>();
		Set<Pos> deck = new HashSet<>();
		nearest.forEach((at, height) -> {
			Pos block = new Pos(at.x(), height.y(), at.z());
			blocks.add(block);
			if (column(at.x(), at.z()).kind() == Kind.WATER) {
				deck.add(block);
			}
		});
		return new PathPlan(fromTheEntrance, blocks, deck, PathPlan.DEFAULT_SURFACE);
	}

	private static long key(int x, int z) {
		return ((long) x << 30) + z;
	}
}
