package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public final class ConstructionPlanner {
	public static final String AIR = "minecraft:air";
	public static final String FILL_BLOCK = "minecraft:dirt";
	public static final int CLEAR_HEIGHT = 32;
	public static final double LABOUR_PER_ITEM = 1;

	private static final Comparator<Pos> COLUMN_ORDER = Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z);
	private static final Comparator<Pos> BOTTOM_UP = Comparator.comparingInt(Pos::y).thenComparing(COLUMN_ORDER);
	private static final Comparator<Pos> TOP_DOWN = Comparator.comparingInt((Pos p) -> -p.y()).thenComparing(COLUMN_ORDER);

	private ConstructionPlanner() {
	}

	public static List<WorkItem> planNew(Map<Pos, String> template, Set<Pos> footprint, int buffer, int targetY,
			Set<Pos> roads, TerrainView terrain) {
		return planNew(template, footprint, buffer, targetY, roads, Set.of(), terrain);
	}

	public static List<WorkItem> planNew(Map<Pos, String> template, Set<Pos> footprint, int buffer, int targetY,
			Set<Pos> roads, Set<Pos> protectedArea, TerrainView terrain) {
		Set<Pos> columns = columns(footprint);
		Set<Pos> excluded = columns(protectedArea);
		excluded.removeAll(columns);
		List<WorkItem> items = new ArrayList<>(clearAndLevel(columns, excluded, buffer, targetY, roads, terrain));
		items.addAll(places(template, template.keySet(), terrain));
		return items;
	}

	public static List<WorkItem> planUpgrade(Map<Pos, String> from, Map<Pos, String> to, Set<Pos> newFootprint,
			Set<Pos> oldFootprint, int buffer, int targetY, Set<Pos> roads, TerrainView terrain) {
		return planUpgrade(from, to, newFootprint, oldFootprint, buffer, targetY, roads, Set.of(), terrain);
	}

	public static List<WorkItem> planUpgrade(Map<Pos, String> from, Map<Pos, String> to, Set<Pos> newFootprint,
			Set<Pos> oldFootprint, int buffer, int targetY, Set<Pos> roads, Set<Pos> protectedArea,
			TerrainView terrain) {
		Set<Pos> oldColumns = columns(oldFootprint);
		Set<Pos> grown = columns(newFootprint);
		grown.removeAll(oldColumns);
		Set<Pos> excluded = columns(protectedArea);
		excluded.removeAll(grown);
		excluded.addAll(oldColumns);
		List<WorkItem> items = new ArrayList<>(clearAndLevel(grown, excluded, buffer, targetY, roads, terrain));

		from.keySet().stream()
			.filter(p -> !to.containsKey(p) && !roads.contains(p))
			.sorted(TOP_DOWN)
			.forEach(p -> items.add(new WorkItem(WorkKind.REMOVE, p, AIR, from.get(p), LABOUR_PER_ITEM)));

		Set<Pos> changed = new HashSet<>();
		to.forEach((p, block) -> {
			if (!Objects.equals(from.get(p), block)) {
				changed.add(p);
			}
		});
		items.addAll(places(to, changed, terrain));
		return items;
	}

	public static List<WorkItem> planDemolition(StandingBlocks standing, double refund) {
		List<Map.Entry<Pos, String>> sorted = standing.blocks().entrySet().stream()
			.sorted(Map.Entry.comparingByKey(TOP_DOWN))
			.toList();
		List<WorkItem> items = new ArrayList<>();
		for (int k = 0; k < sorted.size(); k++) {
			boolean salvage = Math.floor((k + 1) * refund) > Math.floor(k * refund);
			Map.Entry<Pos, String> e = sorted.get(k);
			items.add(new WorkItem(salvage ? WorkKind.SALVAGE : WorkKind.REMOVE, e.getKey(),
				standing.remainsAt(e.getKey()), e.getValue(), LABOUR_PER_ITEM));
		}
		return items;
	}

	public static long demolitionRefund(long blocks, SimConfig config) {
		return (long) Math.floor(Math.max(0, blocks) * config.demolitionRefund());
	}

	private static List<WorkItem> clearAndLevel(Set<Pos> columns, Set<Pos> excluded, int buffer, int targetY,
			Set<Pos> roads, TerrainView terrain) {
		Set<Pos> area = withBuffer(columns, buffer);
		area.removeAll(excluded);

		List<WorkItem> clears = new ArrayList<>();
		Set<Pos> cleared = new HashSet<>();
		for (Pos column : sortedColumns(area)) {
			int surface = terrain.surfaceY(column.x(), column.z());
			int top = Math.max(surface, targetY) + CLEAR_HEIGHT;
			int bottom = Math.min(surface, targetY);
			for (int y = top; y >= bottom; y--) {
				Pos p = new Pos(column.x(), y, column.z());
				String block = terrain.blockAt(p);
				if (terrain.isLoose(block) && !roads.contains(p)) {
					clears.add(new WorkItem(WorkKind.CLEAR, p, AIR, block, LABOUR_PER_ITEM));
					cleared.add(p);
				}
			}
		}

		List<WorkItem> levels = new ArrayList<>();
		for (Pos column : sortedColumns(columns)) {
			int surface = terrain.surfaceY(column.x(), column.z());
			for (int y = surface; y > targetY; y--) {
				addLevel(levels, new Pos(column.x(), y, column.z()), AIR, roads, cleared, terrain);
			}
			for (int y = surface + 1; y <= targetY; y++) {
				addLevel(levels, new Pos(column.x(), y, column.z()), FILL_BLOCK, roads, cleared, terrain);
			}
		}

		List<WorkItem> items = new ArrayList<>(clears);
		items.addAll(levels);
		return items;
	}

	private static void addLevel(List<WorkItem> levels, Pos p, String target, Set<Pos> roads, Set<Pos> cleared,
			TerrainView terrain) {
		if (!roads.contains(p) && !cleared.contains(p)) {
			levels.add(new WorkItem(WorkKind.LEVEL, p, target, terrain.blockAt(p), LABOUR_PER_ITEM));
		}
	}

	private static List<WorkItem> places(Map<Pos, String> template, Set<Pos> positions, TerrainView terrain) {
		Comparator<Pos> order = Comparator.comparingInt(Pos::y)
			.thenComparing(p -> terrain.isAttachment(template.get(p)))
			.thenComparing(COLUMN_ORDER);
		return positions.stream()
			.sorted(order)
			.map(p -> new WorkItem(WorkKind.PLACE, p, template.get(p), LABOUR_PER_ITEM))
			.toList();
	}

	private static Set<Pos> columns(Set<Pos> footprint) {
		Set<Pos> columns = new HashSet<>();
		footprint.forEach(p -> columns.add(new Pos(p.x(), 0, p.z())));
		return columns;
	}

	private static Set<Pos> withBuffer(Set<Pos> columns, int buffer) {
		Set<Pos> area = new HashSet<>();
		for (Pos c : columns) {
			for (int dx = -buffer; dx <= buffer; dx++) {
				for (int dz = -buffer; dz <= buffer; dz++) {
					area.add(new Pos(c.x() + dx, 0, c.z() + dz));
				}
			}
		}
		return area;
	}

	private static List<Pos> sortedColumns(Set<Pos> columns) {
		TreeSet<Pos> sorted = new TreeSet<>(COLUMN_ORDER);
		sorted.addAll(columns);
		return List.copyOf(sorted);
	}
}
