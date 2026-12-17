package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.Found;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.NotFound;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class RouteSearch {
	public static final int CELL = 16;
	public static final String NO_ROUTE = "no land route";
	public static final String TOO_LONG = "route too long";

	private static final int[] DX = {0, 1, 1, 1, 0, -1, -1, -1};
	private static final int[] DZ = {-1, -1, 0, 1, 1, 1, 0, -1};
	private static final double FREE_GRADE = 1.0 / 16;
	private static final double MAX_GRADE = 0.10;
	private static final double SLOPE_WEIGHT = 2;
	private static final double EARTHWORK_WEIGHT = 1.5;
	private static final double RIVER_COST = 64;
	private static final double DIAGONAL_RIVER_COST = 48;
	private static final double RIVER_TURN_COST = 16;
	private static final double TURN_COST = 8;
	private static final int MAX_TURN_STEPS = 1;
	private static final int STRAIGHT_AFTER_TURN = 2;
	private static final int MIN_MARGIN_CELLS = 16;

	private RouteSearch() {
	}

	private record Cell(int groundY, boolean ocean, boolean river) {
	}

	private record State(int cx, int cz, int heading, int straightToGo) {
	}

	private record Entry(State state, double cost, double estimate, double length, boolean finished)
		implements Comparable<Entry> {
		@Override
		public int compareTo(Entry other) {
			return Double.compare(estimate, other.estimate);
		}
	}

	public static SearchResult find(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end,
		CardinalDir endOut, Set<Long> closedCells, SearchLimits limits) {
		Search search = new Search(probe, closedCells, limits, cellOf(start, startOut), cellOf(end, endOut),
			startOut.ordinal() * 2, endOut.opposite().ordinal() * 2);
		return search.run();
	}

	private static int[] cellOf(Vec3d node, CardinalDir out) {
		int x = (int) Math.floor(node.x() + out.dx() * CELL);
		int z = (int) Math.floor(node.z() + out.dz() * CELL);
		return new int[] {x >> 4, z >> 4};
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
		private final SearchLimits limits;
		private final int[] startCell;
		private final int[] endCell;
		private final int startHeading;
		private final int endHeading;
		private final int minX;
		private final int maxX;
		private final int minZ;
		private final int maxZ;
		private final Map<Long, Cell> cells = new HashMap<>();
		private final Map<State, Double> best = new HashMap<>();
		private final Map<State, State> parent = new HashMap<>();
		private boolean truncated;

		Search(TerrainProbe probe, Set<Long> closed, SearchLimits limits, int[] startCell, int[] endCell,
			int startHeading, int endHeading) {
			this.probe = probe;
			this.closed = closed;
			this.limits = limits;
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
			State first = new State(startCell[0], startCell[1], startHeading, 0);
			best.put(first, 0.0);
			open.add(new Entry(first, 0, heuristic(first), 0, false));
			while (!open.isEmpty()) {
				Entry entry = open.poll();
				if (entry.finished) {
					return new Found(pathTo(entry.state));
				}
				if (entry.cost > best.getOrDefault(entry.state, Double.MAX_VALUE)) {
					continue;
				}
				if (isEnd(entry.state)) {
					if (turnSteps(entry.state.heading, endHeading) > allowedTurn(entry.state)) {
						continue;
					}
					double total = entry.cost + TURN_COST * turnSteps(entry.state.heading, endHeading);
					open.add(new Entry(entry.state, total, total, entry.length, true));
					continue;
				}
				if (best.size() > limits.maxNodes()) {
					return new NotFound(TOO_LONG);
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
				State to = new State(from.cx + DX[heading], from.cz + DZ[heading], heading,
					step != 0 ? STRAIGHT_AFTER_TURN : Math.max(0, from.straightToGo - 1));
				if (!passable(to.cx, to.cz) || !cornersClear(from, heading)) {
					continue;
				}
				double distance = CELL * Math.sqrt(DX[heading] * DX[heading] + DZ[heading] * DZ[heading]);
				double length = entry.length + distance;
				if (length > limits.maxLength()) {
					truncated = true;
					continue;
				}
				double cost = entry.cost + stepCost(from, to, distance, Math.abs(step));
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

		private double stepCost(State from, State to, double distance, int turnSteps) {
			Cell a = cell(from.cx, from.cz);
			Cell b = cell(to.cx, to.cz);
			double rise = Math.abs(b.groundY - a.groundY);
			double grade = rise / distance;
			double cost = distance + TURN_COST * turnSteps;
			if (grade > MAX_GRADE) {
				cost += distance * SLOPE_WEIGHT * MAX_GRADE + (rise - MAX_GRADE * distance) * EARTHWORK_WEIGHT;
			} else if (grade > FREE_GRADE) {
				cost += distance * SLOPE_WEIGHT * grade;
			}
			if (b.river) {
				cost += RIVER_COST;
				if (to.heading % 2 == 1) {
					cost += DIAGONAL_RIVER_COST;
				}
			}
			if (a.river || b.river) {
				cost += RIVER_TURN_COST * turnSteps;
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
			return !closed.contains(new ChunkKey(cx, cz).packed()) && !cell(cx, cz).ocean;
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
