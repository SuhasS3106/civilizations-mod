package io.github.suhass3106.civilizations.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SquareWaystoneTest {
	private static final int LEVELS = 5;
	private static final TestShapes SHAPES = new TestShapes();

	private record OpenAir() implements TerrainView {
		@Override
		public String blockAt(Pos pos) {
			return BlockStrings.AIR;
		}

		@Override
		public int surfaceY(int x, int z) {
			return 0;
		}

		@Override
		public boolean isLoose(String block) {
			return false;
		}

		@Override
		public boolean isAttachment(String block) {
			return false;
		}
	}

	private static Template square(int level, int rotation) {
		return SHAPES.get("civilizations:town_square/level_" + level, rotation);
	}

	private static Pos bell(Template template) {
		List<Pos> bells = template.blocks().entrySet().stream()
			.filter(entry -> BlockNames.id(entry.getValue()).equals("minecraft:bell")).map(Map.Entry::getKey).toList();
		assertEquals(1, bells.size(), template.id());
		return bells.getFirst();
	}

	private static Template with(Template template, Map<Pos, String> blocks) {
		return new Template(template.id(), blocks, template.footprint(), template.entrance(), template.ledger());
	}

	@Test
	void theWaystoneTakesTheCentreAndTheBellStandsBehindIt() {
		List<Pos> behind = List.of(new Pos(0, 0, -2), new Pos(2, 0, 0), new Pos(0, 0, 2), new Pos(-2, 0, 0));
		List<String> front = List.of("south", "west", "north", "east");
		for (int level = 1; level <= LEVELS; level++) {
			for (int rotation = 0; rotation < 4; rotation++) {
				Template before = square(level, rotation);
				Template after = SquareWaystone.inCentre(before, rotation);
				Pos centre = bell(before);
				Pos step = behind.get(rotation);
				String name = "level " + level + " rotation " + rotation;
				assertEquals("waystones:andesite_waystone[facing=" + front.get(rotation) + ",half=lower]",
					after.blocks().get(centre.offset(0, -1, 0)), name);
				assertEquals("waystones:andesite_waystone[facing=" + front.get(rotation) + ",half=upper]",
					after.blocks().get(centre), name);
				assertEquals(centre.offset(step.x(), 0, step.z()), bell(after), name);
				assertEquals(before.blocks().get(centre.offset(0, -1, 0)),
					after.blocks().get(bell(after).offset(0, -1, 0)), name);
				assertTrue(after.blocks().containsKey(bell(after).offset(0, -2, 0)), name + " has ground below the bell");
				assertEquals(before.blocks().size() + 2, after.blocks().size(), name);
			}
		}
	}

	@Test
	void noUpgradeTouchesTheWaystone() {
		for (int level = 1; level < LEVELS; level++) {
			Template from = square(level, 0);
			Template to = square(level + 1, 0);
			Pos centre = bell(from);
			Pos shift = new Pos(centre.x() - bell(to).x(), centre.y() - bell(to).y(), centre.z() - bell(to).z());
			PlacedTemplate old = SquareWaystone.inCentre(from, 0).at(new Pos(0, 0, 0));
			PlacedTemplate grown = SquareWaystone.inCentre(to, 0).at(shift);
			List<WorkItem> items = ConstructionPlanner.planUpgrade(old.blocks(), grown.blocks(), grown.footprint(),
				old.footprint(), 0, 0, Set.of(), new OpenAir());
			assertFalse(items.isEmpty());
			assertTrue(items.stream().noneMatch(item -> item.pos().equals(centre)
				|| item.pos().equals(centre.offset(0, -1, 0))), "upgrade from level " + level);
		}
	}

	@Test
	void otherBuildingsStayAsTheyAre() {
		Template hall = SHAPES.get("civilizations:town_hall/level_1", 0);
		assertSame(hall, SquareWaystone.inCentre(hall, 0));
	}

	@Test
	void aSquareWithoutABellOrWithoutSpaceStaysAsItIs() {
		Template square = square(1, 0);
		Map<Pos, String> silent = new HashMap<>(square.blocks());
		silent.remove(bell(square));
		Template withoutBell = with(square, silent);
		assertSame(withoutBell, SquareWaystone.inCentre(withoutBell, 0));

		Map<Pos, String> full = new HashMap<>(square.blocks());
		full.put(bell(square).offset(0, 0, -2), "minecraft:stone");
		Template withoutSpace = with(square, full);
		assertSame(withoutSpace, SquareWaystone.inCentre(withoutSpace, 0));
	}

	@Test
	void theCentreIsFoundWithAndWithoutTheWaystone() {
		for (int rotation = 0; rotation < 4; rotation++) {
			Template before = square(3, rotation);
			Template after = SquareWaystone.inCentre(before, rotation);
			assertEquals(SquareWaystone.places(before, rotation), SquareWaystone.places(after, rotation));
			assertEquals(bell(before), SquareWaystone.places(after, rotation).orElseThrow().centre());
			assertEquals(bell(after), SquareWaystone.places(after, rotation).orElseThrow().behind());
		}
	}
}
