package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class RailVoxelizer {
	public static final String BALLAST = "civilizations:ballast_layer";
	public static final String BRICK_LAYER = "civilizations:stone_brick_layer";
	public static final String GRASS = "civilizations:grass_layer";
	public static final String BRICKS = "minecraft:stone_bricks";
	public static final String WALL = "minecraft:stone_brick_wall";
	public static final String LOG = "minecraft:spruce_log[axis=y]";
	public static final String HANGING_LANTERN = "minecraft:lantern[hanging=true]";
	public static final String STANDING_LANTERN = "minecraft:lantern[hanging=false]";
	public static final String DIRT = "minecraft:dirt";
	public static final String STONE = "minecraft:stone";
	public static final String AIR = "minecraft:air";
	public static final int CLEARANCE = 6;
	public static final int RIB_EVERY = 5;
	public static final String GLOWSTONE = "minecraft:glowstone";
	public static final int GLOW_PHASE = 2;
	public static final int GLOW_HEIGHT = 2;
	public static final int LANTERN_EVERY = 10;
	private static final double WALL_WIDTH = 1;
	private static final int WALKWAY = 2;
	private static final int MAX_FLOOR_RISE = 64;
	private static final double SNAP = 1e-6;

	private RailVoxelizer() {
	}

	private record ColumnPos(int x, int z) {
	}

	private static Set<ColumnPos> lanternAnchors(RailEdge edge) {
		Set<ColumnPos> anchors = new HashSet<>();
		for (RailSpline track : edge.curves()) {
			for (double s = LANTERN_EVERY; s < track.length(); s += LANTERN_EVERY) {
				Vec3d p = track.sampleAt(s);
				anchors.add(new ColumnPos((int) Math.floor(p.x() + SNAP), (int) Math.floor(p.z() + SNAP)));
			}
		}
		return anchors;
	}

	public static VoxelResult stamp(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain,
			RailSettings settings) {
		return stamp(edge, chunk, s0, s1, terrain, settings, pos -> false);
	}

	public static VoxelResult stamp(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain,
			RailSettings settings, Predicate<Pos> kept) {
		Plan plan = new Plan(terrain, lanternAnchors(edge), edge.bridges, kept);
		for (Column column : RailColumns.of(edge, chunk, s0, s1, terrain)) {
			plan.column(column, settings.maxPierHeight());
			if (plan.blockedAt != null) {
				return new VoxelResult(List.of(), Optional.of(plan.blockedAt));
			}
		}
		return new VoxelResult(plan.items(), Optional.empty());
	}

	public static List<WorkItem> repair(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain,
			RailSettings settings, Predicate<Pos> kept) {
		if (edge.bridges.stream().noneMatch(span -> span.sStart() <= s1 && span.sEnd() >= s0)) {
			return bedOnly(edge, chunk, s0, s1, terrain).stream().filter(item -> !kept.test(item.pos())).toList();
		}
		Plan plan = new Plan(terrain, Set.of(), edge.bridges, kept);
		for (Column column : RailColumns.of(edge, chunk, s0, s1, terrain)) {
			if (edge.bridges.stream().anyMatch(span -> span.contains(column.s()))) {
				plan.column(column, settings.maxPierHeight());
			} else if (column.isInTheBed()) {
				plan.slice = plan.slices.computeIfAbsent((int) Math.floor(column.s()), k -> new Slice());
				bed(column).forEach((pos, block) -> plan.place(Stage.BED, pos, block));
			}
		}
		plan.slices.values().forEach(slice -> slice.clears.clear());
		return plan.items();
	}

	public static List<WorkItem> bedOnly(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain) {
		List<WorkItem> items = new ArrayList<>();
		for (Column column : centreColumns(edge, chunk, s0, s1, terrain)) {
			bed(column).forEach((pos, target) -> {
				String current = terrain.blockAt(pos);
				boolean free = isAir(current) || terrain.fluid(current) || terrain.removable(pos, current);
				if (!current.equals(target) && free) {
					items.add(new WorkItem(WorkKind.PLACE, pos, target, 1));
				}
			});
		}
		return items;
	}

	public static List<WorkItem> removeBed(RailEdge edge, ChunkKey chunk, double s0, double s1, RailTerrain terrain) {
		List<WorkItem> items = new ArrayList<>();
		for (Column column : centreColumns(edge, chunk, s0, s1, terrain)) {
			bed(column).forEach((pos, target) -> {
				String current = terrain.blockAt(pos);
				if (BlockNames.id(current).equals(BlockNames.id(target))) {
					items.add(new WorkItem(WorkKind.CLEAR, pos, AIR, current, 1));
				}
			});
		}
		return items;
	}

	private static List<Column> centreColumns(RailEdge edge, ChunkKey chunk, double s0, double s1,
			RailTerrain terrain) {
		return RailColumns.of(edge, chunk, s0, s1, terrain).stream().filter(Column::isInTheBed).toList();
	}

	private static Map<Pos, String> bed(Column column) {
		Bed b = new Bed(column);
		Map<Pos, String> blocks = new LinkedHashMap<>();
		blocks.put(new Pos(column.x(), b.layerY - 1, column.z()), BlockNames.layers(b.material, 16));
		if (b.layers > 0) {
			blocks.put(new Pos(column.x(), b.layerY, column.z()), BlockNames.layers(b.material, b.layers));
		}
		return blocks;
	}

	private static boolean isAir(String block) {
		return block.equals(AIR) || block.equals("minecraft:cave_air") || block.equals("minecraft:void_air");
	}

	private static int layersOf(double height) {
		return (int) Math.round((height - Math.floor(height)) * 16);
	}

	private record Bed(double top, int layerY, int layers, int clearFrom, String material) {
		Bed(Column column) {
			this(column, RailColumns.bedTop(column.trackY()));
		}

		private Bed(Column column, double top) {
			this(top, (int) Math.floor(top), layersOf(top),
				layersOf(top) == 0 ? (int) Math.floor(top) : (int) Math.floor(top) + 1,
				column.kind() == ColumnCase.TUNNEL || column.kind() == ColumnCase.BRIDGE ? BRICK_LAYER : BALLAST);
		}
	}

	private enum Stage {
		FILL,
		BED,
		DECO,
		HANGING
	}

	private record Placement(Stage stage, String block) {
	}

	private static final class Slice {
		final Map<Pos, String> clears = new LinkedHashMap<>();
		final Map<Pos, Placement> places = new LinkedHashMap<>();
	}

	private static final class Plan {
		private final RailTerrain terrain;
		private final Set<ColumnPos> lanternColumns;
		private final List<BridgeSpan> spans;
		private final Predicate<Pos> kept;
		private final TreeMap<Integer, Slice> slices = new TreeMap<>();
		private Slice slice;
		Pos blockedAt;

		Plan(RailTerrain terrain, Set<ColumnPos> lanternColumns, List<BridgeSpan> spans, Predicate<Pos> kept) {
			this.terrain = terrain;
			this.lanternColumns = lanternColumns;
			this.spans = spans;
			this.kept = kept;
		}

		void column(Column column, int maxPierHeight) {
			slice = slices.computeIfAbsent((int) Math.floor(column.s()), k -> new Slice());
			int sliceIndex = (int) Math.floor(column.s());
			Bed b = new Bed(column);
			int x = column.x();
			int z = column.z();
			int ground = terrain.groundY(x, z);
			double outside = column.outside();
			Optional<BridgeSpan> span = spans.stream()
				.filter(s -> s.style() == BridgeStyle.CANTILEVER && s.contains(column.s())
					&& CantileverBridge.inCore(s, column.s()))
				.findFirst();
			if (span.isPresent()) {
				cantilever(column, span.get(), b, ground, sliceIndex, maxPierHeight);
				return;
			}
			if (column.isInTheBed()) {
				centre(column, b, ground, sliceIndex, maxPierHeight, true);
				return;
			}
			if (outside <= WALL_WIDTH && column.kind() == ColumnCase.TUNNEL) {
				tunnelWall(x, z, b, sliceIndex);
			} else if (outside <= WALL_WIDTH && column.kind() == ColumnCase.BRIDGE) {
				bridgeWall(x, z, b, sliceIndex);
				pier(x, z, b, ground, sliceIndex, maxPierHeight);
			} else if (outside <= WALL_WIDTH) {
				lineSides(x, z, b);
			}
			if (column.kind() == ColumnCase.CUTTING) {
				cuttingSlope(x, z, b.top + outside, ground);
			}
			if (column.kind() == ColumnCase.EMBANKMENT) {
				embankmentSlope(x, z, b.top - outside, ground);
			}
		}

		private void cantilever(Column column, BridgeSpan span, Bed b, int ground, int sliceIndex, int maxPierHeight) {
			int x = column.x();
			int z = column.z();
			if (column.isInTheBed()) {
				centre(column, b, ground, sliceIndex, maxPierHeight, false);
			}
			int fromTrack = RailColumns.blocksFromTheTrack(column.outside());
			if (fromTrack == WALKWAY) {
				for (int y = b.clearFrom; y < b.clearFrom + CLEARANCE; y++) {
					clear(new Pos(x, y, z));
				}
			}
			int deckY = b.layerY - 1;
			int floor = ground;
			while (floor - ground < MAX_FLOOR_RISE && terrain.fluid(terrain.blockAt(new Pos(x, floor, z)))) {
				floor++;
			}
			for (CantileverBridge.Piece p : CantileverBridge.pieces(span, column.s(), fromTrack, deckY, b.clearFrom,
					ground, floor, maxPierHeight)) {
				Pos pos = new Pos(x, p.y(), z);
				switch (p.role()) {
					case STRUCTURE -> place(p.y() < deckY ? Stage.FILL : Stage.BED, pos, p.block());
					case DECORATION -> decorate(Stage.DECO, pos, p.block());
					case HANGING -> decorate(Stage.HANGING, pos, p.block());
				}
			}
		}

		private void decorate(Stage stage, Pos pos, String block) {
			String current = terrain.blockAt(pos);
			if (isAir(current) || terrain.fluid(current) || terrain.removable(pos, current)) {
				slice.places.put(pos, new Placement(stage, block));
			}
		}

		private void centre(Column column, Bed b, int ground, int sliceIndex, int maxPierHeight, boolean withPier) {
			int x = column.x();
			int z = column.z();
			bed(column).forEach((pos, block) -> place(Stage.BED, pos, block));
			int roof = b.clearFrom + CLEARANCE;
			int clearTo = column.kind() == ColumnCase.TUNNEL ? roof - 1 : Math.max(roof - 1, ground - 1);
			for (int y = clearTo; y >= b.clearFrom; y--) {
				clear(new Pos(x, y, z));
			}
			switch (column.kind()) {
				case TUNNEL -> {
					place(Stage.DECO, new Pos(x, roof, z), BRICKS);
					if (lanternColumns.contains(new ColumnPos(x, z))) {
						place(Stage.HANGING, new Pos(x, roof - 1, z), HANGING_LANTERN);
					}
				}
				case EMBANKMENT -> fillUp(x, z, ground, b.layerY - 2, STONE);
				case BRIDGE -> {
					if (withPier) {
						pier(x, z, b, ground, sliceIndex, maxPierHeight);
					}
				}
				default -> {
				}
			}
			if (clearTo < roof) {
				lineIfLoose(new Pos(x, roof, z));
			}
		}

		private void pier(int x, int z, Bed b, int ground, int sliceIndex, int maxPierHeight) {
			BridgePier.blocks(sliceIndex, x, z, b.layerY - 2, ground, maxPierHeight)
				.forEach((y, block) -> place(Stage.FILL, new Pos(x, y, z), block));
		}

		private void tunnelWall(int x, int z, Bed b, int sliceIndex) {
			int roof = b.clearFrom + CLEARANCE;
			boolean rib = Math.floorMod(sliceIndex, RIB_EVERY) == 0;
			boolean glow = Math.floorMod(sliceIndex, RIB_EVERY) == GLOW_PHASE;
			for (int y = b.layerY - 1; y < roof; y++) {
				boolean inClearance = y >= b.clearFrom;
				String block = rib && inClearance ? LOG : BRICKS;
				if (glow && y == b.clearFrom + GLOW_HEIGHT) {
					block = GLOWSTONE;
				}
				place(Stage.DECO, new Pos(x, y, z), block);
			}
			place(Stage.DECO, new Pos(x, roof, z), BRICKS);
		}

		private void bridgeWall(int x, int z, Bed b, int sliceIndex) {
			for (int y = b.layerY - 1; y < b.clearFrom; y++) {
				place(Stage.BED, new Pos(x, y, z), BRICKS);
			}
			place(Stage.DECO, new Pos(x, b.clearFrom, z), WALL);
			if (Math.floorMod(sliceIndex, LANTERN_EVERY) == 0) {
				place(Stage.DECO, new Pos(x, b.clearFrom + 1, z), STANDING_LANTERN);
			}
		}

		private void lineSides(int x, int z, Bed b) {
			for (int y = b.clearFrom; y < b.clearFrom + CLEARANCE; y++) {
				lineIfLoose(new Pos(x, y, z));
			}
		}

		private void cuttingSlope(int x, int z, double surface, int ground) {
			int surfaceBlock = (int) Math.floor(surface);
			int layers = layersOf(surface);
			int from = layers == 0 ? surfaceBlock : surfaceBlock + 1;
			for (int y = ground - 1; y >= from; y--) {
				clear(new Pos(x, y, z));
			}
			if (layers > 0 && surfaceBlock < ground) {
				place(Stage.DECO, new Pos(x, surfaceBlock, z), BlockNames.layers(GRASS, layers));
			}
		}

		private void embankmentSlope(int x, int z, double surface, int ground) {
			int surfaceBlock = (int) Math.floor(surface);
			if (surfaceBlock - 1 < ground) {
				return;
			}
			fillUp(x, z, ground, surfaceBlock - 2, STONE);
			place(Stage.FILL, new Pos(x, surfaceBlock - 1, z), DIRT);
			int layers = layersOf(surface);
			if (layers > 0) {
				place(Stage.DECO, new Pos(x, surfaceBlock, z), BlockNames.layers(GRASS, layers));
			}
		}

		private void fillUp(int x, int z, int from, int to, String block) {
			for (int y = from; y <= to; y++) {
				place(Stage.FILL, new Pos(x, y, z), block);
			}
		}

		private void lineIfLoose(Pos pos) {
			String current = terrain.blockAt(pos);
			if (terrain.gravity(current) || terrain.fluid(current)) {
				place(Stage.DECO, pos, BRICKS);
			}
		}

		private void clear(Pos pos) {
			String current = terrain.blockAt(pos);
			if (kept.test(pos) || isAir(current) || !allowed(pos, current)) {
				return;
			}
			slice.clears.putIfAbsent(pos, current);
		}

		private void place(Stage stage, Pos pos, String block) {
			String current = terrain.blockAt(pos);
			if (kept.test(pos) || !isAir(current) && !allowed(pos, current)) {
				return;
			}
			slice.places.put(pos, new Placement(stage, block));
		}

		private boolean allowed(Pos pos, String current) {
			if (terrain.fluid(current) || terrain.removable(pos, current)) {
				return true;
			}
			if (blockedAt == null) {
				blockedAt = pos;
			}
			return false;
		}

		List<WorkItem> items() {
			List<WorkItem> items = new ArrayList<>();
			Set<Pos> prePlaced = new HashSet<>();
			Set<Pos> displaced = new HashSet<>();
			for (Slice s : slices.values()) {
				s.places.entrySet().stream()
					.filter(e -> solidLining(e.getValue().block()) && touchesFluid(e.getKey()))
					.filter(e -> !terrain.blockAt(e.getKey()).equals(e.getValue().block()))
					.sorted(Comparator.comparingInt(e -> e.getKey().y()))
					.forEach(e -> {
						prePlaced.add(e.getKey());
						items.add(new WorkItem(WorkKind.PLACE, e.getKey(), e.getValue().block(), 1));
					});
			}
			for (Slice s : slices.values()) {
				Stream.concat(s.clears.keySet().stream(), s.places.keySet().stream())
					.distinct()
					.filter(pos -> !prePlaced.contains(pos) && terrain.fluid(terrain.blockAt(pos)))
					.sorted(Comparator.comparingInt(Pos::y))
					.forEach(pos -> {
						displaced.add(pos);
						items.add(new WorkItem(WorkKind.PLACE, pos, STONE, 1));
					});
			}
			for (Slice s : slices.values()) {
				s.clears.entrySet().stream()
					.filter(e -> !s.places.containsKey(e.getKey()))
					.sorted(Comparator.comparingInt((Map.Entry<Pos, String> e) -> -e.getKey().y()))
					.forEach(e -> items.add(displaced.contains(e.getKey())
						? new WorkItem(WorkKind.REMOVE, e.getKey(), AIR, STONE, 1)
						: new WorkItem(WorkKind.CLEAR, e.getKey(), AIR, e.getValue(), 1)));
				for (Stage stage : Stage.values()) {
					s.places.entrySet().stream()
						.filter(e -> e.getValue().stage() == stage && !prePlaced.contains(e.getKey()))
						.filter(e -> !terrain.blockAt(e.getKey()).equals(e.getValue().block()))
						.sorted(Comparator.comparingInt(e -> e.getKey().y()))
						.forEach(e -> items.add(new WorkItem(WorkKind.PLACE, e.getKey(), e.getValue().block(), 1)));
				}
			}
			return items;
		}

		private boolean solidLining(String block) {
			return block.equals(BRICKS) || block.equals(LOG) || block.equals(STONE) || block.equals(DIRT) || block.equals(GLOWSTONE)
				|| block.equals(BlockNames.layers(BRICK_LAYER, 16)) || block.equals(BlockNames.layers(BALLAST, 16));
		}

		private boolean touchesFluid(Pos pos) {
			if (terrain.fluid(terrain.blockAt(pos))) {
				return true;
			}
			for (Pos n : pos.neighbours6()) {
				if (terrain.fluid(terrain.blockAt(n))) {
					return true;
				}
			}
			return false;
		}
	}
}
