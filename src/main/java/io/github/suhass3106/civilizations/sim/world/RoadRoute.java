package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Exit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;

final class RoadRoute {
	private static final int STEP = 8;
	private static final int ACROSS = SettlementSites.CELL / STEP;
	private static final int BORDER = RoadPlanner.FREE_BORDER + STEP;
	private static final int PAD_MARGIN = 16;
	private static final int TRACK_MARGIN = 40;
	private static final int EXIT_HALF = 32;
	private static final int ROAD_MARGIN = 16;
	private static final int EXIT_LENGTH = 24;
	private static final double HEIGHT_COST = 4;
	private static final double RIVER_COST = 6;

	private final int minX;
	private final int minZ;
	private final List<GroundPad> pads;
	private final WorldSampler sampler;
	private final GroundShape ground;
	private final Land[] lands = new Land[ACROSS * ACROSS];
	private final double[] heights = new double[ACROSS * ACROSS];
	private final boolean[] nearRoad = new boolean[ACROSS * ACROSS];

	private record Step(int node, double estimate) {
	}

	RoadRoute(SiteKey cell, List<GroundPad> pads, WorldSampler sampler) {
		this.minX = cell.cellX() * SettlementSites.CELL;
		this.minZ = cell.cellZ() * SettlementSites.CELL;
		this.pads = pads;
		this.sampler = sampler;
		this.ground = new GroundShape(pads, sampler::roughY);
		Arrays.fill(heights, Double.NaN);
	}

	void closeNear(List<RoadColumn> line) {
		for (RoadColumn column : line) {
			for (int x = column.x() - ROAD_MARGIN; x <= column.x() + ROAD_MARGIN; x += STEP) {
				for (int z = column.z() - ROAD_MARGIN; z <= column.z() + ROAD_MARGIN; z += STEP) {
					nearRoad[node(x, z)] = true;
				}
			}
		}
	}

	Optional<List<Pos>> find(Exit from, Exit to) {
		int start = outside(from);
		int goal = outside(to);
		if (!open(start) || !open(goal)) {
			return Optional.empty();
		}
		int[] previous = new int[heights.length];
		double[] cost = new double[heights.length];
		boolean[] done = new boolean[heights.length];
		Arrays.fill(cost, Double.POSITIVE_INFINITY);
		PriorityQueue<Step> queue = new PriorityQueue<>(
			Comparator.comparingDouble(Step::estimate).thenComparingInt(Step::node));
		cost[start] = 0;
		previous[start] = start;
		queue.add(new Step(start, distance(start, goal)));
		while (!queue.isEmpty()) {
			int node = queue.remove().node();
			if (node == goal) {
				return Optional.of(trace(previous, goal));
			}
			if (done[node]) {
				continue;
			}
			done[node] = true;
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					int next = node + dx * ACROSS + dz;
					if (done[next] || !open(next)) {
						continue;
					}
					double total = cost[node] + distance(node, next) + HEIGHT_COST * Math.abs(height(next) - height(node))
						+ (land(next) == Land.RIVER ? RIVER_COST : 0);
					if (total < cost[next]) {
						cost[next] = total;
						previous[next] = node;
						queue.add(new Step(next, total + distance(next, goal)));
					}
				}
			}
		}
		return Optional.empty();
	}

	private List<Pos> trace(int[] previous, int goal) {
		Deque<Pos> path = new ArrayDeque<>();
		int node = goal;
		path.addFirst(new Pos(x(node), 0, z(node)));
		while (previous[node] != node) {
			node = previous[node];
			path.addFirst(new Pos(x(node), 0, z(node)));
		}
		return new ArrayList<>(path);
	}

	private int outside(Exit exit) {
		return node(exit.x() + exit.dx() * EXIT_LENGTH, exit.z() + exit.dz() * EXIT_LENGTH);
	}

	private boolean open(int node) {
		int insideX = x(node) - minX;
		int insideZ = z(node) - minZ;
		return Math.min(insideX, insideZ) >= BORDER && Math.max(insideX, insideZ) <= SettlementSites.CELL - BORDER
			&& !nearRoad[node]
			&& land(node) != Land.OCEAN
			&& pads.stream().allMatch(pad -> clearOf(pad, x(node), z(node)));
	}

	private static boolean clearOf(GroundPad pad, int x, int z) {
		boolean atAnExit = Math.min(Math.abs(x - pad.centreX()), Math.abs(z - pad.centreZ())) <= EXIT_HALF;
		return pad.distance(x, z) >= (atAnExit ? PAD_MARGIN : TRACK_MARGIN);
	}

	private Land land(int node) {
		if (lands[node] == null) {
			lands[node] = sampler.land(x(node), z(node));
		}
		return lands[node];
	}

	private double height(int node) {
		if (Double.isNaN(heights[node])) {
			double surfaceY = ground.at(x(node), z(node)).map(GroundShape.Column::surfaceY)
				.orElseGet(() -> (double) sampler.roughY(x(node), z(node)));
			heights[node] = Math.max(surfaceY, sampler.seaLevel());
		}
		return heights[node];
	}

	private double distance(int a, int b) {
		return Math.hypot(x(a) - x(b), z(a) - z(b));
	}

	private int node(int x, int z) {
		return Math.floorDiv(x - minX + STEP / 2, STEP) * ACROSS + Math.floorDiv(z - minZ + STEP / 2, STEP);
	}

	private int x(int node) {
		return minX + node / ACROSS * STEP;
	}

	private int z(int node) {
		return minZ + node % ACROSS * STEP;
	}
}
