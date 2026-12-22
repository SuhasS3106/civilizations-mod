package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RoadNetwork {
	private static final int MAX_GAP = 2;
	private static final int MAX_SEED_HEIGHT = 2;

	private RoadNetwork() {
	}

	public static Set<Pos> connected(Pos centre, Set<Pos> pathBlocks) {
		return connected(centre, pathBlocks, 1);
	}

	public static Set<Pos> connected(Pos centre, Set<Pos> pathBlocks, int seedRadius) {
		return connected(centre, Set.of(), pathBlocks, seedRadius);
	}

	public static Set<Pos> connected(Pos centre, Set<Pos> centreFootprint, Set<Pos> pathBlocks, int seedRadius) {
		Set<Pos> seedColumns = new HashSet<>();
		addColumnsNear(centre, seedRadius, seedColumns);
		centreFootprint.forEach(column -> addColumnsNear(column, seedRadius, seedColumns));
		Set<Pos> network = new HashSet<>();
		Deque<Pos> frontier = new ArrayDeque<>();
		for (Pos start : pathBlocks) {
			boolean seed = Math.abs(start.y() - centre.y()) <= MAX_SEED_HEIGHT
				&& seedColumns.contains(new Pos(start.x(), 0, start.z()));
			if (seed && network.add(start)) {
				frontier.add(start);
			}
		}
		while (!frontier.isEmpty()) {
			for (Pos next : steps(frontier.poll())) {
				if (pathBlocks.contains(next) && network.add(next)) {
					frontier.add(next);
				}
			}
		}
		return network;
	}

	public static boolean touches(Pos entrance, Set<Pos> network) {
		for (Pos side : entrance.neighbours4()) {
			if (network.contains(side) || network.contains(side.offset(0, -1, 0))) {
				return true;
			}
		}
		return false;
	}

	private static void addColumnsNear(Pos middle, int radius, Set<Pos> columns) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				columns.add(new Pos(middle.x() + dx, 0, middle.z() + dz));
			}
		}
	}

	private static List<Pos> steps(Pos from) {
		List<Pos> out = new ArrayList<>(36);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx * dz != 0 || dx + dz == 0) {
					continue;
				}
				for (int distance = 1; distance <= MAX_GAP + 1; distance++) {
					for (int dy = -1; dy <= 1; dy++) {
						out.add(from.offset(dx * distance, dy, dz * distance));
					}
				}
			}
		}
		return out;
	}
}
