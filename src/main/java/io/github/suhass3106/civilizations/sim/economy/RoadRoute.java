package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.PriorityQueue;

public final class RoadRoute {
	public static final int MAX_EXPANSIONS = 60_000;
	public static final int MARGIN = 32;
	public static final int MAX_STEP_UP = 1;
	private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	public interface Terrain {
		OptionalInt groundY(int x, int z);
	}

	private record Frontier(int x, int z, int cost, int estimate) {
	}

	private RoadRoute() {
	}

	public static void assign(Link link, Pos from, Pos to, Terrain terrain) {
		Optional<List<Pos>> found = find(from, to, terrain);
		link.path.clear();
		if (found.isPresent()) {
			link.path.addAll(found.get());
			link.state = LinkState.WORKING;
		} else {
			link.state = LinkState.NO_ROUTE;
		}
	}

	public static Optional<List<Pos>> find(Pos from, Pos to, Terrain terrain) {
		Box box = new Box(Math.min(from.x(), to.x()) - MARGIN, Math.min(from.z(), to.z()) - MARGIN,
			Math.max(from.x(), to.x()) + MARGIN, Math.max(from.z(), to.z()) + MARGIN);
		Map<Long, Integer> cost = new HashMap<>();
		Map<Long, Pos> at = new HashMap<>();
		Map<Long, Long> parent = new HashMap<>();
		PriorityQueue<Frontier> open = new PriorityQueue<>(Comparator.comparingInt(Frontier::estimate));
		long start = key(from.x(), from.z());
		cost.put(start, 0);
		at.put(start, from);
		open.add(new Frontier(from.x(), from.z(), 0, estimate(from.x(), from.z(), to)));
		int expansions = 0;
		while (!open.isEmpty()) {
			Frontier current = open.poll();
			long currentKey = key(current.x(), current.z());
			if (current.cost() > cost.get(currentKey)) {
				continue;
			}
			if (current.x() == to.x() && current.z() == to.z()) {
				return Optional.of(rebuild(currentKey, at, parent));
			}
			expansions++;
			if (expansions > MAX_EXPANSIONS) {
				return Optional.empty();
			}
			Pos here = at.get(currentKey);
			for (int[] step : STEPS) {
				int nx = current.x() + step[0];
				int nz = current.z() + step[1];
				if (!box.contains(nx, nz)) {
					continue;
				}
				OptionalInt ground = terrain.groundY(nx, nz);
				if (ground.isEmpty() || Math.abs(ground.getAsInt() - here.y()) > MAX_STEP_UP) {
					continue;
				}
				int next = current.cost() + 1;
				long nextKey = key(nx, nz);
				if (next < cost.getOrDefault(nextKey, Integer.MAX_VALUE)) {
					cost.put(nextKey, next);
					at.put(nextKey, new Pos(nx, ground.getAsInt(), nz));
					parent.put(nextKey, currentKey);
					open.add(new Frontier(nx, nz, next, next + estimate(nx, nz, to)));
				}
			}
		}
		return Optional.empty();
	}

	private static List<Pos> rebuild(long goal, Map<Long, Pos> at, Map<Long, Long> parent) {
		List<Pos> path = new ArrayList<>();
		long key = goal;
		path.add(at.get(key));
		while (parent.containsKey(key)) {
			key = parent.get(key);
			path.add(at.get(key));
		}
		Collections.reverse(path);
		return path;
	}

	private static int estimate(int x, int z, Pos to) {
		return Math.abs(x - to.x()) + Math.abs(z - to.z());
	}

	private static long key(int x, int z) {
		return ((long) x << 32) ^ (z & 0xffffffffL);
	}

	private record Box(int minX, int minZ, int maxX, int maxZ) {
		boolean contains(int x, int z) {
			return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
		}
	}
}
