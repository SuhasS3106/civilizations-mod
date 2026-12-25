package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.world.StarFort.Kind;
import io.github.suhass3106.civilizations.sim.world.StarFort.Part;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StarFortTest {
	private static final int X = 400;
	private static final int Z = -900;
	private static final int SEEDS = 12;
	private static final TestShapes SHAPES = new TestShapes();

	private static SettlementPlan capital(long seed) {
		return SettlementPlanner.plan(new SettlementSite(new SiteKey(0, -2, 0), true, X, Z, 70, "minecraft:plains", seed),
			SHAPES);
	}

	private static Set<Pos> columns(TestShapes shapes, Part part) {
		Set<Pos> columns = new HashSet<>();
		shapes.get(part.kind().templateId, part.rotation()).footprint()
			.forEach(p -> columns.add(new Pos(p.x() + part.origin().x() - X, 0, p.z() + part.origin().z() - Z)));
		return columns;
	}

	private static Set<Pos> columns(TestShapes shapes, List<Part> parts) {
		Set<Pos> all = new HashSet<>();
		parts.forEach(part -> all.addAll(columns(shapes, part)));
		return all;
	}

	private static boolean reachesTheCentre(Set<Pos> walls) {
		int edge = 140;
		Deque<Pos> open = new ArrayDeque<>(List.of(new Pos(edge, 0, edge)));
		Set<Pos> seen = new HashSet<>(open);
		while (!open.isEmpty()) {
			Pos pos = open.poll();
			if (pos.x() == 0 && pos.z() == 0) {
				return true;
			}
			for (Pos next : pos.neighbours4()) {
				if (Math.abs(next.x()) <= edge && Math.abs(next.z()) <= edge && !walls.contains(next) && seen.add(next)) {
					open.add(next);
				}
			}
		}
		return false;
	}

	@Test
	void partsConnectWithoutAGap() {
		for (long seed = 0; seed < SEEDS; seed++) {
			List<Part> parts = StarFort.plan(capital(seed), SHAPES);
			assertEquals(4, parts.stream().filter(part -> part.kind() == Kind.CORNER).count());
			assertEquals(4, parts.stream().filter(part -> part.kind() == Kind.GATE).count());
			Set<Pos> all = columns(SHAPES, parts);
			assertEquals(parts.stream().mapToInt(part -> columns(SHAPES, part).size()).sum(), all.size(), "two parts overlap");
			assertFalse(reachesTheCentre(all), "a gap, seed " + seed);
		}
	}

	@Test
	void sizeComesFromTheTemplate() {
		TestShapes wide = new TestShapes().box(Kind.WALL.templateId, 5, 4).box(Kind.CORNER.templateId, 10, 10);
		List<Part> parts = StarFort.plan(SettlementPlanner.plan(capital(1).site(), wide), wide);
		assertFalse(reachesTheCentre(columns(wide, parts)));
		assertTrue(parts.stream().filter(part -> part.kind() == Kind.WALL)
			.allMatch(part -> columns(wide, part).size() == 20));
	}

	@Test
	void townWithoutAWallHasNoFort() {
		SettlementSite village = new SettlementSite(new SiteKey(0, -2, 1), false, X, Z, 70, "minecraft:plains", 1);
		assertTrue(StarFort.plan(SettlementPlanner.plan(village, SHAPES), SHAPES).isEmpty());
	}

	@Test
	void housesAndFieldsStopFewParts() {
		for (long seed = 0; seed < SEEDS; seed++) {
			SettlementPlan town = capital(seed);
			Set<Pos> plots = new HashSet<>();
			town.plots().forEach(plot -> SHAPES.get(plot.templateId(), plot.rotation()).footprint().forEach(p ->
				plots.add(new Pos(p.x() + plot.origin().x() - X, 0, p.z() + plot.origin().z() - Z))));
			List<Part> parts = StarFort.plan(town, SHAPES);
			long blocked = parts.stream().filter(part -> columns(SHAPES, part).stream().anyMatch(plots::contains)).count();
			assertTrue(blocked * 10 <= parts.size(), blocked + " of " + parts.size() + ", seed " + seed);
		}
	}

	private static PlacedTemplate placed(Part part) {
		return SHAPES.get(part.kind().templateId, part.rotation()).at(part.origin());
	}

	private static Building building(Village town, String definitionId, Part part) {
		return new Building(town.newId(), definitionId, 1, part.origin(), part.rotation(), placed(part).footprint(), 0, 0);
	}

	@Test
	void theTownBuildsOnePartAfterTheOther() {
		Village town = new Village(1, "Fort", new Pos(X, 70, Z), 1L);
		List<Part> plan = StarFort.plan(capital(1), SHAPES);
		assertFalse(FortWork.hasStarted(town));
		for (Part part : plan) {
			assertEquals(part, FortWork.next(town, plan, StarFortTest::placed).orElseThrow());
			town.buildings.add(building(town, part.kind().definitionId, part));
		}
		assertTrue(FortWork.hasStarted(town));
		assertEquals(Optional.empty(), FortWork.next(town, plan, StarFortTest::placed));
		assertEquals(0, FortWork.blocked(town, plan, StarFortTest::placed));
	}

	@Test
	void buildingInTheWayStopsThePart() {
		Village town = new Village(1, "Fort", new Pos(X, 70, Z), 1L);
		List<Part> plan = StarFort.plan(capital(1), SHAPES);
		town.buildings.add(building(town, Building.HOUSE, plan.getFirst()));
		assertEquals(plan.get(1), FortWork.next(town, plan, StarFortTest::placed).orElseThrow());
		assertEquals(1, FortWork.blocked(town, plan, StarFortTest::placed));
	}
}
