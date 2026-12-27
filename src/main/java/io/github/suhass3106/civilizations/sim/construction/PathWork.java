package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PathWork {
	private static final int CELLS_IN_A_PART = 8;
	private static final int PILLAR_STEP = 4;
	private static final String PILLAR = "minecraft:oak_log";
	private static final Comparator<Pos> COLUMN_ORDER = Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z);

	private PathWork() {
	}

	public static List<WorkItem> of(PathPlan path, TerrainView terrain) {
		Map<Pos, Pos> open = new HashMap<>();
		path.blocks().forEach(block -> open.put(column(block), block));
		List<Pos> fromTheRoad = path.line().reversed();
		List<WorkItem> work = new ArrayList<>();
		for (int start = 0; start < fromTheRoad.size(); start += CELLS_IN_A_PART) {
			List<Pos> cells = fromTheRoad.subList(start, Math.min(fromTheRoad.size(), start + CELLS_IN_A_PART));
			List<Pos> part = new ArrayList<>();
			Set<Pos> pillars = new HashSet<>();
			for (int i = 0; i < cells.size(); i++) {
				takeAround(cells.get(i), open, part);
				if (i % PILLAR_STEP == 0) {
					pillars.add(column(cells.get(i)));
				}
			}
			part.sort(COLUMN_ORDER);
			part.forEach(block -> clear(block, terrain, work));
			part.forEach(block -> lay(block, path, pillars.contains(column(block)), terrain, work));
		}
		return work;
	}

	private static void takeAround(Pos middle, Map<Pos, Pos> open, List<Pos> part) {
		for (int dx = -PathPlan.HALF_WIDTH; dx <= PathPlan.HALF_WIDTH; dx++) {
			for (int dz = -PathPlan.HALF_WIDTH; dz <= PathPlan.HALF_WIDTH; dz++) {
				Pos block = open.remove(new Pos(middle.x() + dx, 0, middle.z() + dz));
				if (block != null) {
					part.add(block);
				}
			}
		}
	}

	private static void clear(Pos block, TerrainView terrain, List<WorkItem> work) {
		int top = Math.max(block.y(), terrain.surfaceY(block.x(), block.z())) + ConstructionPlanner.CLEAR_HEIGHT;
		for (int y = top; y > block.y(); y--) {
			Pos above = new Pos(block.x(), y, block.z());
			String standing = terrain.blockAt(above);
			if (terrain.isLoose(standing)) {
				work.add(new WorkItem(WorkKind.CLEAR, above, ConstructionPlanner.AIR, standing,
					ConstructionPlanner.LABOUR_PER_ITEM));
			}
		}
	}

	private static void lay(Pos block, PathPlan path, boolean pillar, TerrainView terrain, List<WorkItem> work) {
		int surface = terrain.surfaceY(block.x(), block.z());
		for (int y = surface; y > block.y(); y--) {
			level(new Pos(block.x(), y, block.z()), ConstructionPlanner.AIR, terrain, work);
		}
		boolean bridge = path.deck().contains(block);
		for (int y = surface + 1; y < block.y() && (!bridge || pillar); y++) {
			level(new Pos(block.x(), y, block.z()), bridge ? PILLAR : ConstructionPlanner.FILL_BLOCK, terrain, work);
		}
		level(block, bridge ? PathPlan.DECK_BLOCK : path.surface(), terrain, work);
	}

	private static void level(Pos pos, String target, TerrainView terrain, List<WorkItem> work) {
		work.add(new WorkItem(WorkKind.LEVEL, pos, target, terrain.blockAt(pos), ConstructionPlanner.LABOUR_PER_ITEM));
	}

	private static Pos column(Pos pos) {
		return new Pos(pos.x(), 0, pos.z());
	}
}
