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

	private enum Phase { FIRST_LEGS, SECOND_LEGS, MORE_CORNERS, FINISHED }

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
	private final List<Branch> branches = new ArrayList<>();
	private final PriorityQueue<Waiting> queue = new PriorityQueue<>(
		Comparator.comparingInt(Waiting::leastCorners).thenComparingDouble(Waiting::leastCost));
	private Phase phase = Phase.FIRST_LEGS;
	private Step start;
	private Step walker;
	private int walkerDirection;
	private int nextBranch;
	private Optional<Step> best = Optional.empty();
	private BitSet done;
	private int steps;
	private long work;
	private Optional<PathPlan> result = Optional.empty();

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
		PathPlanner planner = start(entrance, outward, network, ground);
		planner.search(Long.MAX_VALUE);
		return planner.result();
	}

	public static PathPlanner start(Pos entrance, Pos outward, Set<Pos> network, PathGround ground) {
		PathPlanner planner = new PathPlanner(network, ground);
		if (network.isEmpty()) {
			planner.finish(Optional.empty());
		} else {
			planner.startAt(entrance.x() + outward.x() * ENTRANCE_TO_MIDDLE,
				entrance.z() + outward.z() * ENTRANCE_TO_MIDDLE, entrance.y() - 1);
		}
		return planner;
	}

	public long search(long limit) {
		work = 0;
		while (phase != Phase.FINISHED && work < limit) {
			switch (phase) {
				case FIRST_LEGS -> walkTheFirstLeg();
				case SECOND_LEGS -> walkTheSecondLeg();
				default -> searchMoreCorners();
			}
		}
		return work;
	}

	public boolean isFinished() {
		return phase == Phase.FINISHED;
	}

	public Optional<PathPlan> result() {
		return result;
	}

	private void finish(Optional<Step> end) {
		result = end.map(this::toPlan);
		phase = Phase.FINISHED;
	}

	private void startAt(int x, int z, int y) {
		if (!setSearchedArea(x, z) || !fits(x, z, y)) {
			finish(Optional.empty());
			return;
		}
		start = new Step(x, z, y, ANY_DIRECTION, 0, 0, 1, 0, null);
		walker = start;
		if (joins(start)) {
			finish(Optional.of(start));
		}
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

	private void walkTheFirstLeg() {
		Step step = advance(walker, walkerDirection);
		if (step != null && !joins(step)) {
			addBranch(step, (walkerDirection + 1) % DX.length);
			addBranch(step, (walkerDirection + 3) % DX.length);
			if (!leavesTheTown(step)) {
				walker = step;
				return;
			}
		} else if (step != null) {
			best = cheaper(best, step);
		}
		walker = start;
		walkerDirection++;
		if (walkerDirection == DX.length) {
			branches.sort(Comparator.comparingDouble(Branch::leastCost));
			phase = Phase.SECOND_LEGS;
			startTheNextBranch();
		}
	}

	private void walkTheSecondLeg() {
		Step step = advance(walker, walkerDirection);
		if (step != null && joins(step)) {
			best = cheaper(best, step);
			startTheNextBranch();
		} else if (step == null || leavesTheTown(step)) {
			startTheNextBranch();
		} else {
			walker = step;
		}
	}

	private void startTheNextBranch() {
		boolean canBeCheaper = nextBranch < branches.size()
			&& best.filter(found -> branches.get(nextBranch).leastCost() >= found.cost()).isEmpty();
		if (canBeCheaper) {
			walker = branches.get(nextBranch).corner();
			walkerDirection = branches.get(nextBranch).direction();
			nextBranch++;
		} else if (best.isPresent()) {
			finish(best);
		} else {
			done = new BitSet(DX.length * columns.length);
			queue.add(new Waiting(start, 0, 0));
			phase = Phase.MORE_CORNERS;
		}
	}

	private static Optional<Step> cheaper(Optional<Step> best, Step other) {
		return best.isPresent() && best.get().cost() <= other.cost() ? best : Optional.of(other);
	}

	private void addBranch(Step corner, int direction) {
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

	private boolean leavesTheTown(Step step) {
		return switch (step.direction()) {
			case 0 -> step.z() < minZ;
			case 1 -> step.x() > maxX;
			case 2 -> step.z() > maxZ;
			default -> step.x() < minX;
		};
	}

	private void searchMoreCorners() {
		work++;
		if (queue.isEmpty() || steps >= MAX_STEPS) {
			finish(Optional.empty());
			return;
		}
		Step step = queue.poll().step();
		if (step.previous() != null && isDone(step)) {
			return;
		}
		steps++;
		if (joins(step)) {
			finish(Optional.of(step));
			return;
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

	private boolean isDone(Step step) {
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
		work++;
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
			work++;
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

	private PathPlan toPlan(Step end) {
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
