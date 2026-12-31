package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.Found;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.NotFound;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.DoubleStream;

public final class RouteSearch {
	public static final int CELL = 16;
	public static final String NO_ROUTE = "no land route";
	public static final String TOO_LONG = "route too long";
	public static final String OUT_OF_BUDGET = "planning budget used up";

	private static final int[] DX = {0, 1, 1, 1, 0, -1, -1, -1};
	private static final int[] DZ = {-1, -1, 0, 1, 1, 1, 0, -1};
	private static final double FREE_GRADE = 1.0 / 16;
	private static final double MAX_GRADE = 0.10;
	private static final double SLOPE_WEIGHT = 2;
	private static final double EARTHWORK_WEIGHT = 1.5;
	private static final double RIVER_COST = 64;
	private static final double OTHER_LINE_COST = 48;
	private static final double NO_LEVEL_BRIDGE_COST = 1000;
	private static final double TURN_COST = 8;
	private static final int MAX_TURN_STEPS = 1;
	private static final int LEAST_STRAIGHT_AFTER_TURN = 2;
	private static final double LINE_SHIFT = 12;
	private static final double[] WATER_SAMPLES = {0, 0.2, 0.4, 0.6, 0.8, 1};
	private static final int MIN_MARGIN_CELLS = 16;

	private RouteSearch() {
	}

	private record Cell(int groundY, boolean ocean, boolean river) {
	}

	private record State(int cx, int cz, int heading, int straightToGo) {
	}

	private record Step(int cx, int cz, int heading) {
	}

	private record Entry(State state, double cost, double estimate, double length, boolean finished)
		implements Comparable<Entry> {
		@Override
		public int compareTo(Entry other) {
			return Double.compare(estimate, other.estimate);
		}
	}

	static int runOut(LineBrief brief) {
		return (int) Math.ceil((RailSplineFitter.LEAD_OUT + CELL + brief.cutFromACorner()) / CELL);
	}

	public static SearchResult find(LineBrief brief, SearchLimits limits) {
		return find(brief, limits, 1, new NodeBudget(Long.MAX_VALUE));
	}

	public static SearchResult find(LineBrief brief, SearchLimits limits, int runOutCells, NodeBudget budget) {
		return find(brief, limits, runOutCells, budget, new HardPlaces());
	}

	static SearchResult find(LineBrief brief, SearchLimits limits, int runOutCells, NodeBudget budget, HardPlaces hard) {
		RunOut out = new RunOut(brief, runOutCells);
		if (!out.clear()) {
			return new NotFound(NO_ROUTE);
		}
		Search search = new Search(brief, limits, budget, hard, out.startCell(), out.endCell(), headingFrom(brief),
			headingTo(brief), 0, false);
		SearchResult result = search.run();
		return result instanceof Found found ? new Found(out.wrap(found.path())) : result;
	}

	static SearchResult findVia(LineBrief brief, int viaX, int viaZ, SearchLimits limits, int runOutCells,
		NodeBudget budget, HardPlaces hard) {
		RunOut out = new RunOut(brief, runOutCells);
		int[] via = {viaX >> 4, viaZ >> 4};
		int viaHeading = headingOf(out.endCell()[0] - via[0], out.endCell()[1] - via[1]);
		Search first = new Search(brief, limits, budget, hard, out.startCell(), via, headingFrom(brief), viaHeading, 0, true);
		if (!out.clear() || blocked(brief, via)) {
			return new NotFound(NO_ROUTE);
		}
		SearchResult toVia = first.run();
		if (!(toVia instanceof Found firstLeg)) {
			return toVia;
		}
		Search second = new Search(brief, limits, budget, hard, via, out.endCell(), viaHeading, headingTo(brief),
			first.arrival.straightToGo(), false);
		SearchResult fromVia = second.run();
		if (!(fromVia instanceof Found secondLeg)) {
			return fromVia;
		}
		List<Waypoint> path = new ArrayList<>(firstLeg.path());
		path.addAll(secondLeg.path().subList(1, secondLeg.path().size()));
		if (length(path) > limits.maxLength()) {
			return new NotFound(TOO_LONG);
		}
		return new Found(out.wrap(path));
	}

	public static double length(List<Waypoint> path) {
		double total = 0;
		for (int i = 1; i < path.size(); i++) {
			total += Math.hypot(path.get(i).x() - path.get(i - 1).x(), path.get(i).z() - path.get(i - 1).z());
		}
		return total;
	}

	private static int headingOf(int dx, int dz) {
		double clockwiseFromNorth = Math.atan2(dx, -dz);
		return Math.floorMod((int) Math.round(clockwiseFromNorth / (Math.PI / 4)), 8);
	}

	private static int headingFrom(LineBrief brief) {
		return brief.from().outward().ordinal() * 2;
	}

	private static int headingTo(LineBrief brief) {
		return brief.to().outward().opposite().ordinal() * 2;
	}

	private static boolean blocked(LineBrief brief, int[] cell) {
		return brief.closed().contains(new ChunkKey(cell[0], cell[1]).packed())
			|| brief.probe().ocean(centre(cell[0]), centre(cell[1]));
	}

	private static int[] cellOf(JunctionSpec end, int cells) {
		Vec3d at = end.position().add(end.outward().vector().scale(CELL * cells));
		return new int[] {(int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4};
	}

	private record RunOut(LineBrief brief, int cells) {
		int[] startCell() {
			return cellOf(brief.from(), cells);
		}

		int[] endCell() {
			return cellOf(brief.to(), cells);
		}

		boolean clear() {
			int last = cells > 1 ? cells : 0;
			for (int k = 1; k <= last; k++) {
				if (blocked(brief, cellOf(brief.from(), k)) || blocked(brief, cellOf(brief.to(), k))) {
					return false;
				}
			}
			return true;
		}

		List<Waypoint> wrap(List<Waypoint> path) {
			List<Waypoint> result = new ArrayList<>();
			for (int k = 1; k < cells; k++) {
				result.add(waypoint(cellOf(brief.from(), k)));
			}
			result.addAll(path);
			for (int k = cells - 1; k >= 1; k--) {
				result.add(waypoint(cellOf(brief.to(), k)));
			}
			return result;
		}

		private Waypoint waypoint(int[] cell) {
			int x = centre(cell[0]);
			int z = centre(cell[1]);
			return new Waypoint(x, z, brief.probe().groundY(x, z), brief.probe().river(x, z));
		}
	}

	private static int centre(int cell) {
		return cell * CELL + CELL / 2;
	}

	private static int turnSteps(int from, int to) {
		int diff = Math.floorMod(to - from, 8);
		return Math.min(diff, 8 - diff);
	}

	private static final class Search {
		private final TerrainProbe probe;
		private final Set<Long> closed;
		private final LineCrossings lines;
		private final SearchLimits limits;
		private final NodeBudget budget;
		private final HardPlaces hard;
		private final int[] startCell;
		private final int[] endCell;
		private final int startHeading;
		private final int endHeading;
		private final int minX;
		private final int maxX;
		private final int minZ;
		private final int maxZ;
		private final Map<Long, Cell> cells = new HashMap<>();
		private final Map<Step, Boolean> wetSteps = new HashMap<>();
		private final Map<State, Double> best = new HashMap<>();
		private final Map<State, State> parent = new HashMap<>();
		private final int startStraight;
		private final int straightAfterTurn;
		private final int straightAtWater;
		private final double[] tracksToLookAt;
		private final boolean exactEnd;
		private boolean truncated;
		private State arrival;

		Search(LineBrief brief, SearchLimits limits, NodeBudget budget, HardPlaces hard, int[] startCell, int[] endCell,
			int startHeading, int endHeading, int startStraight, boolean exactEnd) {
			this.hard = hard;
			this.startStraight = startStraight;
			this.exactEnd = exactEnd;
			this.probe = brief.probe();
			this.closed = brief.closed();
			this.lines = brief.lines();
			this.straightAfterTurn = Math.max(LEAST_STRAIGHT_AFTER_TURN,
				(int) Math.ceil((2 * brief.cutFromACorner() + LINE_SHIFT) / CELL) - 1);
			this.tracksToLookAt = DoubleStream.of(0, 0.5, 1)
				.map(share -> share * brief.side() * brief.widthBetweenOuterTracks()).distinct().toArray();
			this.straightAtWater = (int) Math.ceil((brief.cutFromACorner() + BridgeRuns.MARGIN
				+ brief.widthBetweenOuterTracks() + CELL / 2.0) / CELL);
			this.limits = limits;
			this.budget = budget;
			this.startCell = startCell;
			this.endCell = endCell;
			this.startHeading = startHeading;
			this.endHeading = endHeading;
			int span = Math.max(Math.abs(startCell[0] - endCell[0]), Math.abs(startCell[1] - endCell[1]));
			int margin = Math.max(MIN_MARGIN_CELLS, span / 2);
			this.minX = Math.min(startCell[0], endCell[0]) - margin;
			this.maxX = Math.max(startCell[0], endCell[0]) + margin;
			this.minZ = Math.min(startCell[1], endCell[1]) - margin;
			this.maxZ = Math.max(startCell[1], endCell[1]) + margin;
		}

		SearchResult run() {
			PriorityQueue<Entry> open = new PriorityQueue<>();
			State first = new State(startCell[0], startCell[1], startHeading, startStraight);
			best.put(first, 0.0);
			open.add(new Entry(first, 0, heuristic(first), 0, false));
			while (!open.isEmpty()) {
				Entry entry = open.poll();
				if (entry.finished) {
					arrival = entry.state;
					return new Found(pathTo(entry.state));
				}
				if (entry.cost > best.getOrDefault(entry.state, Double.MAX_VALUE)) {
					continue;
				}
				if (isEnd(entry.state)) {
					int turn = turnSteps(entry.state.heading, endHeading);
					if (turn > (exactEnd ? 0 : allowedTurn(entry.state))) {
						continue;
					}
					double total = entry.cost + TURN_COST * turn;
					open.add(new Entry(entry.state, total, total, entry.length, true));
					continue;
				}
				if (best.size() > limits.maxNodes()) {
					return new NotFound(TOO_LONG);
				}
				if (!budget.spend()) {
					return new NotFound(OUT_OF_BUDGET);
				}
				expand(entry, open);
			}
			return new NotFound(truncated ? TOO_LONG : NO_ROUTE);
		}

		private void expand(Entry entry, PriorityQueue<Entry> open) {
			State from = entry.state;
			int allowed = allowedTurn(from);
			for (int step = -allowed; step <= allowed; step++) {
				int heading = Math.floorMod(from.heading + step, 8);
				int cx = from.cx + DX[heading];
				int cz = from.cz + DZ[heading];
				if (!passable(cx, cz) || !cornersClear(from, heading)) {
					continue;
				}
				boolean overWater = wetSteps.computeIfAbsent(new Step(from.cx, from.cz, heading),
					key -> isOverWater(from.cx, from.cz, cx, cz));
				int straight = step != 0 ? straightAfterTurn : Math.max(0, from.straightToGo - 1);
				State to = new State(cx, cz, heading, overWater ? Math.max(straight, straightAtWater) : straight);
				double distance = CELL * Math.sqrt(DX[heading] * DX[heading] + DZ[heading] * DZ[heading]);
				double length = entry.length + distance;
				if (length > limits.maxLength()) {
					truncated = true;
					continue;
				}
				double cost = entry.cost + stepCost(from, to, distance, Math.abs(step), overWater);
				if (cost < best.getOrDefault(to, Double.MAX_VALUE)) {
					best.put(to, cost);
					parent.put(to, from);
					open.add(new Entry(to, cost, cost + heuristic(to), length, false));
				}
			}
		}

		private boolean cornersClear(State from, int heading) {
			if (heading % 2 == 0) {
				return true;
			}
			return !cell(from.cx + DX[heading], from.cz).ocean && !cell(from.cx, from.cz + DZ[heading]).ocean;
		}

		private static int allowedTurn(State state) {
			return state.straightToGo > 0 ? 0 : MAX_TURN_STEPS;
		}

		private boolean isOverWater(int fromX, int fromZ, int toX, int toZ) {
			Vec3d from = new Vec3d(centre(fromX), 0, centre(fromZ));
			Vec3d to = new Vec3d(centre(toX), 0, centre(toZ));
			Vec3d right = to.subtract(from).normalize().cross(Vec3d.UP);
			return hard.isCrossedStraight(fromX, fromZ) || hard.isCrossedStraight(toX, toZ)
				|| Arrays.stream(tracksToLookAt).anyMatch(across -> Arrays.stream(WATER_SAMPLES).anyMatch(share -> {
					Vec3d at = from.lerp(to, share).add(right.scale(across));
					return probe.river((int) Math.floor(at.x()), (int) Math.floor(at.z()));
				}));
		}

		private double stepCost(State from, State to, double distance, int turnSteps, boolean overWater) {
			Cell a = cell(from.cx, from.cz);
			Cell b = cell(to.cx, to.cz);
			double rise = Math.abs(b.groundY - a.groundY);
			double grade = rise / distance;
			double cost = distance + TURN_COST * turnSteps
				+ (lines.areIn(new ChunkKey(to.cx, to.cz)) ? OTHER_LINE_COST : 0);
			if (grade > MAX_GRADE) {
				cost += distance * SLOPE_WEIGHT * MAX_GRADE + (rise - MAX_GRADE * distance) * EARTHWORK_WEIGHT;
			} else if (grade > FREE_GRADE) {
				cost += distance * SLOPE_WEIGHT * grade;
			}
			if (overWater) {
				boolean isTurning = turnSteps > 0 || from.straightToGo > straightAfterTurn + 1 - straightAtWater;
				cost += RIVER_COST + (to.heading % 2 == 1 || isTurning ? NO_LEVEL_BRIDGE_COST : 0);
			}
			return cost;
		}

		private boolean passable(int cx, int cz) {
			if (cx < minX || cx > maxX || cz < minZ || cz > maxZ) {
				return false;
			}
			if (cx == endCell[0] && cz == endCell[1]) {
				return true;
			}
			return !closed.contains(new ChunkKey(cx, cz).packed()) && !hard.isAvoided(cx, cz) && !cell(cx, cz).ocean;
		}

		private Cell cell(int cx, int cz) {
			return cells.computeIfAbsent(new ChunkKey(cx, cz).packed(), key -> {
				int x = centre(cx);
				int z = centre(cz);
				return new Cell(probe.groundY(x, z), probe.ocean(x, z), probe.river(x, z));
			});
		}

		private boolean isEnd(State state) {
			return state.cx == endCell[0] && state.cz == endCell[1];
		}

		private double heuristic(State state) {
			return CELL * Math.hypot(state.cx - endCell[0], state.cz - endCell[1]);
		}

		private List<Waypoint> pathTo(State last) {
			List<Waypoint> path = new ArrayList<>();
			for (State s = last; s != null; s = parent.get(s)) {
				Cell cell = cell(s.cx, s.cz);
				path.add(new Waypoint(centre(s.cx), centre(s.cz), cell.groundY, cell.river));
			}
			Collections.reverse(path);
			return path;
		}
	}
}
