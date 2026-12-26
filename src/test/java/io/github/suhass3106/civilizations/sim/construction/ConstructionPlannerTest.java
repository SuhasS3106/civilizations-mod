package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ConstructionPlannerTest {
	private static final int Y = 64;

	private static Set<Pos> square(int from, int to) {
		Set<Pos> s = new HashSet<>();
		for (int x = from; x <= to; x++) {
			for (int z = from; z <= to; z++) {
				s.add(new Pos(x, Y, z));
			}
		}
		return s;
	}

	private static List<WorkItem> ofKind(List<WorkItem> items, WorkKind kind) {
		return items.stream().filter(i -> i.kind() == kind).toList();
	}

	@Test
	void clearsBufferRing() {
		FlatTerrain t = new FlatTerrain(Y);
		for (int x = -3; x <= 5; x++) {
			for (int z = -3; z <= 5; z++) {
				t.blocks.put(new Pos(x, Y + 1, z), FlatTerrain.FLOWER);
			}
		}
		t.blocks.put(new Pos(9, Y + 1, 9), FlatTerrain.FLOWER);
		List<WorkItem> items = ConstructionPlanner.planNew(Map.of(), square(0, 2), 3, Y, Set.of(), t);
		List<WorkItem> clears = ofKind(items, WorkKind.CLEAR);
		assertEquals(81, clears.size());
		assertTrue(clears.stream().noneMatch(i -> i.pos().equals(new Pos(9, Y + 1, 9))));
	}

	@Test
	void roadBlocksAreNeverTouched() {
		FlatTerrain t = new FlatTerrain(Y);
		Pos road = new Pos(-1, Y, 0);
		t.setSurface(-1, 0, Y);
		t.blocks.put(road, "minecraft:oak_log");
		Pos sunkenRoad = new Pos(1, Y - 1, 1);
		t.setSurface(1, 1, Y - 1);
		List<WorkItem> items = ConstructionPlanner.planNew(Map.of(), square(0, 2), 3, Y, Set.of(road, sunkenRoad), t);
		assertTrue(items.stream().noneMatch(i -> i.pos().equals(road)));
		assertTrue(items.stream().noneMatch(i -> i.pos().equals(sunkenRoad)));
	}

	@Test
	void bufferNeverClearsOtherBuildings() {
		FlatTerrain t = new FlatTerrain(Y);
		Pos crop = new Pos(-2, Y + 1, 0);
		t.blocks.put(crop, FlatTerrain.FLOWER);
		Set<Pos> neighbour = Set.of(new Pos(-2, Y, 0));
		List<WorkItem> items = ConstructionPlanner.planNew(Map.of(), square(0, 2), 3, Y, Set.of(), neighbour, t);
		assertTrue(items.stream().noneMatch(i -> i.pos().equals(crop)));
	}

	@Test
	void clearAndRemoveEndAsAir() {
		FlatTerrain t = new FlatTerrain(Y);
		t.blocks.put(new Pos(0, Y + 1, 0), FlatTerrain.FLOWER);
		WorkItem clear = ofKind(ConstructionPlanner.planNew(Map.of(), square(0, 0), 0, Y, Set.of(), t), WorkKind.CLEAR).get(0);
		assertEquals(ConstructionPlanner.AIR, clear.targetBlock());
		assertEquals(FlatTerrain.FLOWER, clear.expectedBlock());

		WorkItem remove = ConstructionPlanner.planDemolition(
			StandingBlocks.onLand(Map.of(new Pos(0, Y + 1, 0), "minecraft:stone"), Y), 0).get(0);
		assertEquals(ConstructionPlanner.AIR, remove.targetBlock());
		assertEquals("minecraft:stone", remove.expectedBlock());
	}

	@Test
	void levelsHighAndLowColumns() {
		FlatTerrain t = new FlatTerrain(Y);
		t.setSurface(0, 0, Y + 2);
		t.setSurface(1, 0, Y - 1);
		List<WorkItem> levels = ofKind(ConstructionPlanner.planNew(Map.of(), square(0, 1), 0, Y, Set.of(), t), WorkKind.LEVEL);
		assertEquals(3, levels.size());
		assertTrue(levels.contains(new WorkItem(WorkKind.LEVEL, new Pos(0, Y + 2, 0), FlatTerrain.AIR, FlatTerrain.GRASS, 1)));
		assertTrue(levels.contains(new WorkItem(WorkKind.LEVEL, new Pos(0, Y + 1, 0), FlatTerrain.AIR, FlatTerrain.GRASS, 1)));
		assertTrue(levels.contains(new WorkItem(WorkKind.LEVEL, new Pos(1, Y, 0), ConstructionPlanner.FILL_BLOCK, FlatTerrain.AIR, 1)));
	}

	@Test
	void placesBottomToTopSupportsBeforeAttachments() {
		FlatTerrain t = new FlatTerrain(Y);
		Map<Pos, String> template = new LinkedHashMap<>();
		template.put(new Pos(0, Y + 2, 0), "minecraft:oak_planks");
		template.put(new Pos(1, Y + 1, 0), FlatTerrain.TORCH);
		template.put(new Pos(0, Y + 1, 0), "minecraft:oak_planks");
		List<WorkItem> places = ofKind(ConstructionPlanner.planNew(template, square(0, 1), 0, Y, Set.of(), t), WorkKind.PLACE);
		assertEquals(List.of(new Pos(0, Y + 1, 0), new Pos(1, Y + 1, 0), new Pos(0, Y + 2, 0)),
			places.stream().map(WorkItem::pos).toList());
	}

	@Test
	void stagesAreInOrder() {
		FlatTerrain t = new FlatTerrain(Y);
		t.blocks.put(new Pos(0, Y + 1, 0), FlatTerrain.FLOWER);
		t.setSurface(1, 1, Y + 1);
		List<WorkItem> items = ConstructionPlanner.planNew(Map.of(new Pos(0, Y + 1, 1), "minecraft:stone"), square(0, 1), 0, Y, Set.of(), t);
		assertEquals(List.of(WorkKind.CLEAR, WorkKind.LEVEL, WorkKind.PLACE), items.stream().map(WorkItem::kind).toList());
	}

	@Test
	void upgradeTouchesOnlyTheDiff() {
		FlatTerrain t = new FlatTerrain(Y);
		t.blocks.put(new Pos(1, Y + 1, 1), FlatTerrain.FLOWER);
		t.blocks.put(new Pos(3, Y + 1, 0), FlatTerrain.FLOWER);
		Pos kept = new Pos(0, Y + 1, 0);
		Pos changed = new Pos(1, Y + 1, 0);
		Pos dropped = new Pos(0, Y + 2, 0);
		Pos added = new Pos(3, Y + 1, 1);
		Map<Pos, String> from = Map.of(kept, "minecraft:stone", changed, "minecraft:oak_planks", dropped, "minecraft:stone");
		Map<Pos, String> to = Map.of(kept, "minecraft:stone", changed, "minecraft:stone_bricks", added, "minecraft:stone");
		List<WorkItem> items = ConstructionPlanner.planUpgrade(from, to, square(0, 3), square(0, 1), 0, Y, Set.of(), t);

		assertEquals(List.of(new Pos(3, Y + 1, 0)), ofKind(items, WorkKind.CLEAR).stream().map(WorkItem::pos).toList());
		assertEquals(List.of(dropped), ofKind(items, WorkKind.REMOVE).stream().map(WorkItem::pos).toList());
		assertEquals(Set.of(changed, added), Set.copyOf(ofKind(items, WorkKind.PLACE).stream().map(WorkItem::pos).toList()));
		assertFalse(items.stream().anyMatch(i -> i.pos().equals(kept)));
	}

	@Test
	void demolitionIsTopToBottom() {
		Map<Pos, String> blocks = Map.of(new Pos(0, Y + 1, 0), "a", new Pos(0, Y + 3, 0), "b", new Pos(0, Y + 2, 0), "c");
		List<WorkItem> items = ConstructionPlanner.planDemolition(StandingBlocks.onLand(blocks, Y), 0.25);
		assertEquals(List.of(Y + 3, Y + 2, Y + 1), items.stream().map(i -> i.pos().y()).toList());
		assertTrue(items.stream().allMatch(i -> i.kind() == WorkKind.REMOVE || i.kind() == WorkKind.SALVAGE));
	}

	@Test
	void demolitionOnLandLeavesDirtInTheGroundLayer() {
		Map<Pos, String> blocks = Map.of(new Pos(0, Y, 0), "minecraft:farmland", new Pos(1, Y, 0), "minecraft:water",
			new Pos(0, Y + 1, 0), "minecraft:wheat");
		Map<Pos, String> remains = ConstructionPlanner.planDemolition(StandingBlocks.onLand(blocks, Y), 1).stream()
			.collect(Collectors.toMap(WorkItem::pos, WorkItem::targetBlock));
		assertEquals(Map.of(new Pos(0, Y, 0), ConstructionPlanner.FILL_BLOCK, new Pos(1, Y, 0),
			ConstructionPlanner.FILL_BLOCK, new Pos(0, Y + 1, 0), ConstructionPlanner.AIR), remains);
	}

	@Test
	void demolitionOverWaterLeavesNoDirt() {
		Map<Pos, String> blocks = Map.of(new Pos(0, Y, 0), "minecraft:oak_log", new Pos(0, Y + 1, 0), "minecraft:oak_planks");
		assertTrue(ConstructionPlanner.planDemolition(StandingBlocks.overWater(blocks), 0).stream()
			.allMatch(item -> item.targetBlock().equals(ConstructionPlanner.AIR)));
	}

	@Test
	void demolitionSalvagesTheRefundFraction() {
		Map<Pos, String> blocks = new LinkedHashMap<>();
		for (int i = 0; i < 100; i++) {
			blocks.put(new Pos(i, Y + 1, 0), "minecraft:stone");
		}
		SimConfig c = SimConfig.defaults();
		List<WorkItem> items = ConstructionPlanner.planDemolition(StandingBlocks.onLand(blocks, Y), c.demolitionRefund());
		assertEquals(25, ofKind(items, WorkKind.SALVAGE).size());
		assertEquals(75, ofKind(items, WorkKind.REMOVE).size());
		assertEquals(ConstructionPlanner.demolitionRefund(100, c), ofKind(items, WorkKind.SALVAGE).size());
		Map<Pos, String> three = Map.of(new Pos(0, Y, 0), "a", new Pos(1, Y, 0), "b", new Pos(2, Y, 0), "c");
		assertEquals(0, ofKind(ConstructionPlanner.planDemolition(StandingBlocks.onLand(three, Y), c.demolitionRefund()),
			WorkKind.SALVAGE).size());
	}

	@Test
	void demolitionRefundHasNoPositiveLoop() {
		SimConfig c = SimConfig.defaults();
		assertEquals(25, ConstructionPlanner.demolitionRefund(100, c));
		assertEquals(0, ConstructionPlanner.demolitionRefund(3, c));
		for (long n = 0; n < 1000; n++) {
			assertTrue(ConstructionPlanner.demolitionRefund(n, c) <= n * c.demolitionRefund());
		}
	}

	@Test
	void planIsDeterministic() {
		FlatTerrain t = new FlatTerrain(Y);
		t.blocks.put(new Pos(1, Y + 1, 1), FlatTerrain.FLOWER);
		t.blocks.put(new Pos(-1, Y + 1, 2), FlatTerrain.FLOWER);
		Map<Pos, String> template = Map.of(new Pos(0, Y + 1, 0), "a", new Pos(1, Y + 1, 0), "b", new Pos(0, Y + 1, 1), "c");
		assertEquals(ConstructionPlanner.planNew(template, square(0, 1), 2, Y, Set.of(), t),
			ConstructionPlanner.planNew(template, square(0, 1), 2, Y, Set.of(), t));
	}
}
