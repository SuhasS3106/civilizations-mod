package io.github.suhass3106.civilizations.sim.growth;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.kingdom.TestDefinitions;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FarGroundTest {
	private static final TestShapes SHAPES = new TestShapes();
	private static final SettlementPlan PLAN = SettlementPlanner.plan(
		new SettlementSite(new SiteKey(2, -1, 0), false, 3800, -700, 70, "minecraft:plains", 11L), SHAPES);
	private final FarGround ground = FarGround.of(PLAN);

	private static Set<Pos> columns(Building building) {
		Set<Pos> columns = new HashSet<>();
		building.footprint().forEach(p -> columns.add(new Pos(p.x(), 0, p.z())));
		return columns;
	}

	@Test
	void thePlannedHousesStandAtTheNetwork() {
		assertTrue(PLAN.plots().stream().anyMatch(plot -> RoadNetwork.touches(
			SHAPES.get(plot.templateId(), plot.rotation()).at(plot.origin()).entrance(), ground.network())));
	}

	@Test
	void aFarTownGrowsByFiveBuildingsWithoutAnOverlap() {
		CivWorldState state = new CivWorldState();
		Founding.found(state, List.of(PLAN), SHAPES, TestDefinitions::level, SimConfig.defaults());
		Village village = state.villages.getFirst();
		village.treasury.deposit(100_000);
		village.stockpile.setCapacity(100_000);
		Plot house = PLAN.plots().stream().filter(p -> p.definitionId().equals(Building.HOUSE)).findFirst().orElseThrow();
		LevelDefinition level = TestDefinitions.level(house);
		level.cost().forEach(cost -> IntStream.range(0, 100).forEach(i -> cost.giveBack(village)));
		List<Template> rotations = IntStream.range(0, 4).mapToObj(r -> SHAPES.get(house.templateId(), r)).toList();
		int before = village.buildings.size();
		for (int i = 0; i < 5; i++) {
			SiteSearch.Site site = SiteSearch.findWithRoom(village, level, 1, List.of(rotations), ground.network(), 1000,
				state.villages, state.rail, PLAN.wallColumns(SHAPES), ground).orElseThrow();
			village.buildings.add(new Building(village.newId(), Building.HOUSE, 1, site.origin(), site.rotation(),
				site.placed().footprint(), 0, 0));
		}
		List<Building> added = village.buildings.subList(before, before + 5);
		for (Building building : added) {
			Set<Pos> others = new HashSet<>();
			village.buildings.stream().filter(b -> b.id() != building.id()).forEach(b -> others.addAll(columns(b)));
			ground.network().forEach(p -> others.add(new Pos(p.x(), 0, p.z())));
			assertTrue(columns(building).stream().noneMatch(others::contains), "building " + building.id());
		}
	}
}
