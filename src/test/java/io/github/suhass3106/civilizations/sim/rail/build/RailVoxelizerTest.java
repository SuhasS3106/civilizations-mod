package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RailVoxelizerTest {
	private static final ChunkKey ORIGIN = new ChunkKey(0, 0);
	private static final RailSettings SETTINGS = RailSettings.defaults();

	private static RailEdge alongX(double y) {
		return new RailEdge(1, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(-40, y, 8.5), new Vec3d(60, y, 8.5))));
	}

	private static Map<Pos, String> placed(List<WorkItem> items) {
		return items.stream()
			.filter(i -> i.kind() == WorkKind.PLACE)
			.collect(Collectors.toMap(WorkItem::pos, WorkItem::targetBlock, (a, b) -> b));
	}

	private static VoxelResult stamp(RailEdge edge, FakeRailTerrain terrain) {
		return RailVoxelizer.stamp(edge, ORIGIN, 0, 200, terrain, SETTINGS);
	}

	@Test
	void atGradeGivesBallastBedWithTheRightLayers() {
		VoxelResult result = stamp(alongX(64.30), FakeRailTerrain.flat(64));
		Map<Pos, String> placed = placed(result.items());
		assertEquals("civilizations:ballast_layer[layers=4]", placed.get(new Pos(5, 64, 8)));
		assertEquals("civilizations:ballast_layer[layers=16]", placed.get(new Pos(5, 63, 8)));
		assertEquals(Optional.empty(), result.blockedAt());
	}

	private static Set<Pos> allBeds(RailEdge edge) {
		ChunkIndex.reindex(edge);
		return edge.chunkIndex.stream()
			.flatMap(span -> RailVoxelizer.stamp(edge, span.chunk(), span.sMin() - 1, span.sMax(),
				FakeRailTerrain.flat(64), SETTINGS).items().stream())
			.filter(item -> item.targetBlock().startsWith(RailVoxelizer.BALLAST)).map(WorkItem::pos)
			.collect(Collectors.toSet());
	}

	@Test
	void theBedIsFourBlocksWiderForEachTrack() {
		for (int side : List.of(1, -1)) {
			for (int tracks = 1; tracks <= 5; tracks++) {
				RailEdge line = alongX(64);
				line.tracks = tracks;
				line.side = side;
				Set<Integer> across = allBeds(line).stream().filter(at -> at.x() == 5).map(Pos::z)
					.collect(Collectors.toSet());
				assertEquals(4 * tracks + 1, across.size(), side + " " + tracks);
				assertTrue(across.contains(8 + side * (4 * tracks - 2)), side + " " + tracks);
			}
		}
	}

	private static RailEdge wide(double y, int tracks) {
		RailEdge line = alongX(y);
		line.tracks = tracks;
		return line;
	}

	private static Map<Pos, String> after(RailEdge line, FakeRailTerrain terrain) {
		Map<Pos, String> blocks = new HashMap<>();
		for (int chunkZ = 0; chunkZ <= 1; chunkZ++) {
			RailVoxelizer.stamp(line, new ChunkKey(0, chunkZ), 0, 200, terrain, SETTINGS).items()
				.forEach(item -> blocks.put(item.pos(), item.targetBlock()));
		}
		return blocks;
	}

	private static void assertTrainsHaveRoom(RailEdge line, FakeRailTerrain terrain) {
		Map<Pos, String> blocks = after(line, terrain);
		int bed = (int) line.spline().sampleAt(0).y();
		for (int z = 7; z <= 9 + 4 * (line.tracks - 1); z++) {
			for (int x = 0; x < 16; x++) {
				for (int y = bed; y < bed + RailVoxelizer.CLEARANCE - 1; y++) {
					Pos at = new Pos(x, y, z);
					assertEquals(FakeRailTerrain.AIR, blocks.getOrDefault(at, terrain.blockAt(at)), line.tracks + " " + at);
				}
			}
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void nothingIsInTheWayOfATrainOnAnyTrack(int tracks) {
		for (int ground : List.of(60, 63, 64, 67, 80)) {
			assertTrainsHaveRoom(wide(64, tracks), FakeRailTerrain.flat(ground));
		}
		RailEdge bridge = wide(70, tracks);
		bridge.bridges = cantileverEdge().bridges;
		assertTrainsHaveRoom(bridge, FakeRailTerrain.flat(60));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void aTunnelIsOneOpeningBelowOneRoof(int tracks) {
		Map<Pos, String> blocks = after(wide(64, tracks), FakeRailTerrain.flat(80));
		int farWall = 11 + 4 * (tracks - 1);
		for (int z = 5; z <= farWall; z++) {
			assertEquals(RailVoxelizer.BRICKS, blocks.get(new Pos(5, 70, z)), "roof " + z);
		}
		assertTrue(blocks.containsKey(new Pos(5, 66, 5)));
		assertTrue(blocks.containsKey(new Pos(5, 66, farWall)));
		assertFalse(blocks.containsKey(new Pos(5, 66, farWall + 1)));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void aWideBridgeHasItsGirdersOutsideTheOuterTracks(int tracks) {
		RailEdge bridge = wide(70, tracks);
		bridge.bridges = cantileverEdge().bridges;
		Map<Pos, String> blocks = after(bridge, FakeRailTerrain.flat(60));
		int farGirder = 11 + 4 * (tracks - 1);
		for (int x = 0; x < 16; x++) {
			for (int z = 5; z <= farGirder; z++) {
				assertTrue(blocks.containsKey(new Pos(x, 69, z)), "deck " + x + " " + z);
			}
			assertEquals(blocks.get(new Pos(x, 70, 5)), blocks.get(new Pos(x, 70, farGirder)));
			assertNotNull(blocks.get(new Pos(x, 70, farGirder)), "girder " + x);
			assertFalse(blocks.containsKey(new Pos(x, 70, farGirder + 1)));
		}
		for (int z = 5; z <= farGirder; z++) {
			assertEquals(RailVoxelizer.BRICKS, blocks.get(new Pos(0, 60, z)), "pier " + z);
		}
	}

	@Test
	void aSingleTrackCanHaveTheBridgeOfTwoTracks() {
		RailEdge wider = wide(70, 1);
		wider.bridges = cantileverEdge().bridges;
		wider.bridgeTracks = 2;
		RailEdge two = wide(70, 2);
		two.bridges = wider.bridges;
		assertEquals(after(two, FakeRailTerrain.flat(60)), after(wider, FakeRailTerrain.flat(60)));
	}

	@Test
	void eachTrackStandsOnItsOwnGround() {
		FakeRailTerrain slope = new FakeRailTerrain((x, z) -> z < 13 ? 64 : 58);
		Map<Pos, String> blocks = after(wide(64, 3), slope);
		assertTrue(blocks.containsKey(new Pos(8, 60, 16)), "no pier below the outer track");
		FakeRailTerrain hill = new FakeRailTerrain((x, z) -> z < 13 ? 64 : 80);
		assertEquals(RailVoxelizer.BRICKS, after(wide(64, 3), hill).get(new Pos(5, 70, 16)), "no roof on the outer track");
	}

	@Test
	void aThroatHasABedBelowTheCurveOfEachPlace() {
		RailEdge throat = new RailEdge(1, EdgeKind.THROAT, 1, 1, List.of(
			new CubicBezier3D(new Vec3d(40, 64, 8.5), new Vec3d(20, 64, 8.5), new Vec3d(20, 64, 0.5), new Vec3d(0, 64, 0.5)),
			CubicBezier3D.line(new Vec3d(0, 64, 0.5), new Vec3d(-30, 64, 0.5))));
		throat.places = List.of(-2, 0, 2);
		Set<Pos> beds = allBeds(throat);
		for (int place : throat.places) {
			RailSpline way = throat.spline(place);
			for (double s = 1; s < way.length(); s += 1) {
				for (double across : List.of(-1.5, 0.0, 1.5)) {
					Vec3d at = way.sampleAt(s).add(way.right(s).scale(across));
					Pos below = new Pos((int) Math.floor(at.x()), 63, (int) Math.floor(at.z()));
					assertTrue(beds.contains(below), "place " + place + " has no bed at " + below);
				}
			}
		}
	}

	@Test
	void integerBedTopUsesAFullLayer() {
		Map<Pos, String> placed = placed(stamp(alongX(64.0), FakeRailTerrain.flat(64)).items());
		assertEquals("civilizations:ballast_layer[layers=16]", placed.get(new Pos(5, 63, 8)));
		assertFalse(placed.containsKey(new Pos(5, 64, 8)));
	}

	@Test
	void tunnelHasLiningAndALanternEvery10Blocks() {
		RailEdge edge = alongX(64.0);
		Map<Pos, String> placed = placed(stamp(edge, FakeRailTerrain.flat(80)).items());
		assertEquals(RailVoxelizer.BRICKS, placed.get(new Pos(5, 64 + RailVoxelizer.CLEARANCE, 8)));
		assertTrue(placed.containsKey(new Pos(5, 65, 11)));
		assertTrue(placed.containsKey(new Pos(5, 65, 5)));
		long lanterns = placed.values().stream().filter(RailVoxelizer.HANGING_LANTERN::equals).count();
		assertTrue(lanterns >= 1 && lanterns <= 2, "lanterns " + lanterns);
		Pos lantern = placed.entrySet().stream()
			.filter(e -> e.getValue().equals(RailVoxelizer.HANGING_LANTERN))
			.map(Map.Entry::getKey)
			.findFirst()
			.orElseThrow();
		double s = lantern.x() + 0.5 + 40;
		assertEquals(0, Math.floorMod((int) Math.floor(s), RailVoxelizer.LANTERN_EVERY));
		assertTrue(placed.containsValue(RailVoxelizer.LOG));
	}

	@Test
	void tunnelWallsHaveGlowstoneOnBothSidesBetweenTheRibs() {
		Map<Pos, String> placed = placed(stamp(alongX(64.0), FakeRailTerrain.flat(80)).items());
		List<Pos> glow = placed.entrySet().stream()
			.filter(e -> e.getValue().equals(RailVoxelizer.GLOWSTONE))
			.map(Map.Entry::getKey)
			.toList();
		assertEquals(3, glow.stream().filter(p -> p.z() == 5).count(), "left " + glow);
		assertEquals(3, glow.stream().filter(p -> p.z() == 11).count(), "right " + glow);
		for (Pos p : glow) {
			assertEquals(RailVoxelizer.GLOW_PHASE, Math.floorMod(p.x() + 40, RailVoxelizer.RIB_EVERY));
			assertEquals(64 + RailVoxelizer.GLOW_HEIGHT, p.y());
		}
	}

	@Test
	void bridgeHasAPierEvery12Blocks() {
		Map<Pos, String> placed = placed(stamp(alongX(64.0), FakeRailTerrain.flat(44)).items());
		List<Integer> pierXs = placed.entrySet().stream()
			.filter(e -> e.getKey().y() == 44&& BridgePier.PIER_BLOCKS.contains(e.getValue()))
			.map(e -> e.getKey().x())
			.distinct()
			.sorted()
			.toList();
		assertFalse(pierXs.isEmpty());
		for (int x : pierXs) {
			int phase = Math.floorMod(x + 40, BridgePier.EVERY);
			assertTrue(Math.min(phase, BridgePier.EVERY - phase) <= 2, "pier at x " + x);
		}
		assertTrue(placed.containsValue(RailVoxelizer.WALL));
		assertTrue(placed.containsValue(BridgePier.ARCH_SLAB));
	}

	@Test
	void pierCoversTheFullDeckWidth() {
		Map<Pos, String> placed = placed(stamp(alongX(64.0), FakeRailTerrain.flat(44)).items());
		int pierX = placed.keySet().stream()
			.filter(p -> p.y() == 44&& Math.floorMod(p.x() + 40, BridgePier.EVERY) == 0)
			.mapToInt(Pos::x)
			.findFirst()
			.orElseThrow();
		long width = placed.entrySet().stream()
			.filter(e -> e.getKey().x() == pierX && e.getKey().y() == 44
				&& BridgePier.PIER_BLOCKS.contains(e.getValue()))
			.count();
		assertEquals(7, width);
	}

	@Test
	void deepGapStopsThePierAndAddsAnArch() {
		VoxelResult result = stamp(alongX(64.0), FakeRailTerrain.flat(4));
		assertEquals(Optional.empty(), result.blockedAt());
		Map<Pos, String> placed = placed(result.items());
		int pierX = placed.keySet().stream()
			.filter(p -> p.y() == 62 && p.z() == 8 && Math.floorMod(p.x() + 40, BridgePier.EVERY) == 0)
			.mapToInt(Pos::x)
			.findFirst()
			.orElseThrow();
		long pierBlocks = placed.entrySet().stream()
			.filter(e -> e.getKey().x() == pierX && e.getKey().z() == 8 && e.getKey().y() <= 62
				&& BridgePier.PIER_BLOCKS.contains(e.getValue()))
			.count();
		assertEquals(SETTINGS.maxPierHeight(), pierBlocks);
		assertTrue(placed.containsValue(BridgePier.ARCH_SLAB));
	}

	@Test
	void gravelAboveTheClearanceIsLined() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(64);
		Pos gravel = new Pos(5, 64 + RailVoxelizer.CLEARANCE, 8);
		terrain.blocks.put(gravel, "minecraft:gravel");
		Map<Pos, String> placed = placed(stamp(alongX(64.0), terrain).items());
		assertEquals(RailVoxelizer.BRICKS, placed.get(gravel));
	}

	@Test
	void waterBesideTheClearanceIsLined() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(64);
		Pos water = new Pos(5, 65, 11);
		terrain.blocks.put(water, FakeRailTerrain.WATER);
		Map<Pos, String> placed = placed(stamp(alongX(64.0), terrain).items());
		assertEquals(RailVoxelizer.BRICKS, placed.get(water));
	}

	@Test
	void fluidAdjacentWallIsPlacedBeforeClearingInterior() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(75);
		for (int y = 64; y <= 65 + RailVoxelizer.CLEARANCE; y++) {
			terrain.blocks.put(new Pos(5, y, 4), FakeRailTerrain.WATER);
		}
		List<WorkItem> items = stamp(alongX(64.0), terrain).items();
		int wallIndex = -1;
		int clearIndex = Integer.MAX_VALUE;
		for (int i = 0; i < items.size(); i++) {
			WorkItem item = items.get(i);
			if (item.pos().x() != 5) {
				continue;
			}
			if (item.kind() == WorkKind.PLACE && item.pos().z() == 5 && item.pos().y() == 65) {
				wallIndex = i;
			}
			if (item.kind() == WorkKind.CLEAR) {
				clearIndex = Math.min(clearIndex, i);
			}
		}
		assertTrue(wallIndex >= 0 && wallIndex < clearIndex, "wall " + wallIndex + " clear " + clearIndex);
	}

	@Test
	void fluidInTheTunnelIsFilledWithStoneBeforeAnyDigging() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(75);
		for (int x = 0; x < 16; x++) {
			for (int z = 4; z <= 12; z++) {
				for (int y = 64; y <= 65 + RailVoxelizer.CLEARANCE; y++) {
					terrain.blocks.put(new Pos(x, y, z), FakeRailTerrain.WATER);
				}
			}
		}
		List<WorkItem> items = stamp(alongX(64.0), terrain).items();
		Set<Pos> filled = new HashSet<>();
		int lastFill = -1;
		int firstDig = Integer.MAX_VALUE;
		for (int i = 0; i < items.size(); i++) {
			WorkItem item = items.get(i);
			if (item.kind() == WorkKind.PLACE && item.targetBlock().equals(RailVoxelizer.STONE)) {
				filled.add(item.pos());
				lastFill = i;
			}
			if (item.kind() == WorkKind.CLEAR || item.kind() == WorkKind.REMOVE) {
				firstDig = Math.min(firstDig, i);
			}
		}
		assertTrue(lastFill >= 0 && lastFill < firstDig, "last fill " + lastFill + " first dig " + firstDig);
		for (WorkItem item : items) {
			if (item.kind() == WorkKind.REMOVE) {
				assertEquals(RailVoxelizer.STONE, item.expectedBlock());
				assertTrue(filled.contains(item.pos()), "removed but not filled: " + item.pos());
			}
		}
		assertTrue(items.stream().anyMatch(i -> i.kind() == WorkKind.REMOVE), "no fluid cell is dug out");
		assertTrue(items.stream().noneMatch(i -> i.kind() == WorkKind.CLEAR && FakeRailTerrain.WATER.equals(i.expectedBlock())),
			"water is cleared without a fill");
	}

	@Test
	void chestBlocksAndIsNotRemoved() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(64);
		Pos chest = new Pos(5, 65, 8);
		terrain.blocks.put(chest, "minecraft:chest[facing=north]");
		VoxelResult result = stamp(alongX(64.0), terrain);
		assertEquals(Optional.of(chest), result.blockedAt());
		assertTrue(result.items().isEmpty());
	}

	@Test
	void keptBlocksDoNotBlockAndAreNotTouched() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(64);
		Pos sleeper = new Pos(5, 63, 8);
		terrain.blocks.put(sleeper, "minecraft:chest[facing=north]");
		VoxelResult result = RailVoxelizer.stamp(alongX(64.0), ORIGIN, 0, 200, terrain, SETTINGS,
			pos -> pos.x() >= 0 && pos.x() < 10);
		assertEquals(Optional.empty(), result.blockedAt());
		assertTrue(result.items().stream().noneMatch(i -> i.pos().x() >= 0 && i.pos().x() < 10));
		assertFalse(result.items().isEmpty());
	}

	@Test
	void bedOnlyGivesOnlyRailBedBlocks() {
		List<WorkItem> items = RailVoxelizer.bedOnly(alongX(64.30), ORIGIN, 0, 200, FakeRailTerrain.flat(70));
		assertFalse(items.isEmpty());
		assertTrue(items.stream().allMatch(i -> i.kind() == WorkKind.PLACE
			&& (i.targetBlock().startsWith(RailVoxelizer.BALLAST) || i.targetBlock().startsWith(RailVoxelizer.BRICK_LAYER))));
	}

	@Test
	void removeBedClearsOnlyBedBlocks() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(64);
		Pos bed = new Pos(5, 64, 8);
		terrain.blocks.put(bed, "civilizations:ballast_layer[layers=4]");
		List<WorkItem> items = RailVoxelizer.removeBed(alongX(64.30), ORIGIN, 0, 200, terrain);
		assertEquals(List.of(bed), items.stream().map(WorkItem::pos).toList());
		assertEquals(WorkKind.CLEAR, items.get(0).kind());
	}

	@Test
	void clearingComesBeforeTheBedInASlice() {
		List<WorkItem> items = stamp(alongX(64.3), FakeRailTerrain.flat(67)).items();
		Map<Integer, List<WorkItem>> bySlice = items.stream()
			.collect(Collectors.groupingBy(i -> i.pos().x(), Collectors.toList()));
		for (List<WorkItem> slice : bySlice.values()) {
			int lastClear = -1;
			int firstBed = Integer.MAX_VALUE;
			for (int i = 0; i < slice.size(); i++) {
				WorkItem item = slice.get(i);
				if (item.kind() == WorkKind.CLEAR) {
					lastClear = i;
				}
				if (item.targetBlock().startsWith(RailVoxelizer.BALLAST)) {
					firstBed = Math.min(firstBed, i);
				}
			}
			assertTrue(lastClear < firstBed);
		}
	}

	@Test
	void diagonalAndStraightTunnelsPlaceOneLanternPer10Blocks() {
		RailEdge diagonal = new RailEdge(2, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0.5, 64.0, 0.5), new Vec3d(40.5, 64.0, 40.5))));
		ChunkIndex.reindex(diagonal);
		RailEdge straight = new RailEdge(3, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0.5, 64.0, 8.5), new Vec3d(55.5, 64.0, 8.5))));
		ChunkIndex.reindex(straight);
		assertOneLanternEvery10Blocks(diagonal, 5);
		assertOneLanternEvery10Blocks(straight, 5);
	}

	private static void assertOneLanternEvery10Blocks(RailEdge edge, int expected) {
		FakeRailTerrain terrain = FakeRailTerrain.flat(80);
		List<Pos> lanterns = new ArrayList<>();
		for (ChunkSpan span : edge.chunkIndex) {
			VoxelResult result = RailVoxelizer.stamp(edge, span.chunk(), span.sMin() - 1, span.sMax(), terrain, SETTINGS);
			result.items().stream()
				.filter(i -> i.targetBlock().equals(RailVoxelizer.HANGING_LANTERN))
				.map(WorkItem::pos)
				.forEach(lanterns::add);
		}
		assertEquals(expected, lanterns.size(), "lanterns: " + lanterns);
		assertEquals(expected, lanterns.stream().distinct().count(), "no doubles: " + lanterns);
		List<Pos> sorted = lanterns.stream()
			.sorted(java.util.Comparator.comparingDouble(p -> nearestS(edge.spline(), p)))
			.toList();
		for (int i = 0; i < expected; i++) {
			double expectedS = (i + 1) * RailVoxelizer.LANTERN_EVERY;
			double actualS = nearestS(edge.spline(), sorted.get(i));
			assertTrue(Math.abs(actualS - expectedS) <= 1.0, "expected near " + expectedS + " got " + actualS);
		}
	}

	private static double nearestS(RailSpline spline, Pos p) {
		double cx = p.x() + 0.5;
		double cz = p.z() + 0.5;
		double bestS = 0;
		double bestD = Double.MAX_VALUE;
		for (double s = 0; s <= spline.length(); s += 0.25) {
			Vec3d pt = spline.sampleAt(s);
			double d = (pt.x() - cx) * (pt.x() - cx) + (pt.z() - cz) * (pt.z() - cz);
			if (d < bestD) {
				bestD = d;
				bestS = s;
			}
		}
		return bestS;
	}

	@Test
	void cuttingGetsGrassOnTheSlope() {
		Map<Pos, String> placed = placed(stamp(alongX(64.0), FakeRailTerrain.flat(67)).items());
		assertTrue(placed.values().stream().anyMatch(b -> b.startsWith(RailVoxelizer.GRASS)));
	}

	@Test
	void embankmentFillsBelowTheBed() {
		Map<Pos, String> placed = placed(stamp(alongX(64.0), FakeRailTerrain.flat(61)).items());
		assertEquals(RailVoxelizer.STONE, placed.get(new Pos(5, 61, 8)));
		assertTrue(placed.containsValue(RailVoxelizer.DIRT));
		Function<Integer, String> at = y -> placed.get(new Pos(5, y, 8));
		assertEquals("civilizations:ballast_layer[layers=16]", at.apply(63));
	}

	private static void assertHangsAfterTheBlockAbove(List<WorkItem> items) {
		int checked = 0;
		for (int i = 0; i < items.size(); i++) {
			WorkItem lantern = items.get(i);
			if (lantern.kind() != WorkKind.PLACE || !lantern.targetBlock().equals(RailVoxelizer.HANGING_LANTERN)) {
				continue;
			}
			Pos above = new Pos(lantern.pos().x(), lantern.pos().y() + 1, lantern.pos().z());
			int roof = -1;
			for (int j = 0; j < items.size(); j++) {
				if (items.get(j).pos().equals(above) && items.get(j).targetBlock().equals(RailVoxelizer.BRICKS)) {
					roof = j;
				}
			}
			assertTrue(roof >= 0 && roof < i, "lantern at " + lantern.pos());
			checked++;
		}
		assertTrue(checked > 0);
	}

	@Test
	void tunnelLanternComesAfterTheRoof() {
		assertHangsAfterTheBlockAbove(stamp(alongX(64), FakeRailTerrain.flat(71)).items());
	}

	private static RailEdge cantileverEdge() {
		RailEdge edge = alongX(70);
		edge.bridges = List.of(new BridgeSpan(12, 92, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER));
		return edge;
	}

	private static VoxelResult stampChunk(ChunkKey chunk, FakeRailTerrain terrain) {
		return RailVoxelizer.stamp(cantileverEdge(), chunk, 0, 200, terrain, SETTINGS);
	}

	private static int chordY(Map<Pos, String> placed, int x) {
		return placed.entrySet().stream()
			.filter(e -> e.getKey().x() == x && e.getKey().z() == 11 && e.getValue().equals(RailVoxelizer.BRICKS))
			.mapToInt(e -> e.getKey().y())
			.max()
			.orElseThrow();
	}

	@Test
	void cantileverBuildsAPier() {
		Map<Pos, String> placed = placed(stampChunk(ORIGIN, FakeRailTerrain.flat(60)).items());
		assertEquals(RailVoxelizer.BRICKS, placed.get(new Pos(0, 60, 8)));
		assertEquals(RailVoxelizer.BRICKS, placed.get(new Pos(0, 60, 11)));
	}

	@Test
	void oldPiersAreNotPlacedInACantileverSpan() {
		Map<Pos, String> placed = placed(stampChunk(ORIGIN, FakeRailTerrain.flat(60)).items());
		assertFalse(placed.containsKey(new Pos(8, 60, 8)));
	}

	@Test
	void bridgeLanternComesAfterThePortalBeam() {
		assertHangsAfterTheBlockAbove(stampChunk(ORIGIN, FakeRailTerrain.flat(60)).items());
	}

	@Test
	void chestUnderTheTrussDoesNotBlock() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(60);
		Pos chest = new Pos(0, 79, 11);
		terrain.blocks.put(chest, "minecraft:chest[facing=north]");
		VoxelResult result = stampChunk(ORIGIN, terrain);
		assertEquals(Optional.empty(), result.blockedAt());
		assertTrue(result.items().stream().noneMatch(i -> i.pos().equals(chest)));
	}

	@Test
	void walkwayIsCleared() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(60);
		Pos near = new Pos(5, 70, 10);
		Pos far = new Pos(5, 72, 6);
		terrain.blocks.put(near, "minecraft:dirt");
		terrain.blocks.put(far, "minecraft:dirt");
		List<WorkItem> items = stampChunk(ORIGIN, terrain).items();
		for (Pos pos : List.of(near, far)) {
			assertTrue(items.stream().anyMatch(i -> i.kind() == WorkKind.CLEAR && i.pos().equals(pos)), "" + pos);
		}
	}

	@Test
	void chestOnTheDeckStillBlocks() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(60);
		Pos chest = new Pos(5, 70, 8);
		terrain.blocks.put(chest, "minecraft:chest[facing=north]");
		assertEquals(Optional.of(chest), stampChunk(ORIGIN, terrain).blockedAt());
	}

	@Test
	void cantileverMatchesAcrossAChunkBorder() {
		Map<Pos, String> first = placed(stampChunk(ORIGIN, FakeRailTerrain.flat(60)).items());
		Map<Pos, String> second = placed(stampChunk(new ChunkKey(1, 0), FakeRailTerrain.flat(60)).items());
		assertEquals(RailVoxelizer.BRICKS, second.get(new Pos(24, 60, 8)));
		assertEquals(expectedChord(15), chordY(first, 15));
		assertEquals(expectedChord(16), chordY(second, 16));
	}

	private static int expectedChord(int x) {
		BridgeSpan span = cantileverEdge().bridges.get(0);
		return CantileverBridge.pieces(span, x + 40.5, 3, 69, 70, 60, 60, SETTINGS.maxPierHeight()).stream()
			.filter(p -> p.block().equals(RailVoxelizer.BRICKS))
			.mapToInt(CantileverBridge.Piece::y)
			.max()
			.orElseThrow();
	}
}
