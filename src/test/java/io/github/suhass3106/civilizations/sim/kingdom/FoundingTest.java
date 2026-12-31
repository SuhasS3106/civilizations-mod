package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FoundingTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final TestShapes SHAPES = new TestShapes();
	private static final List<SettlementPlan> PLANS = IntStream.range(0, 3).mapToObj(FoundingTest::plan).toList();
	private static final SiteKey CELL = PLANS.get(0).site().key();

	private static SettlementPlan plan(int index) {
		return SettlementPlanner.plan(new SettlementSite(new SiteKey(2, -1, index), index == 0, 3800 + 400 * index, -700,
			70, index == 2 ? "minecraft:snowy_taiga" : "minecraft:plains", 11L + index), SHAPES);
	}

	private static Kingdom found(CivWorldState state) {
		return Founding.found(state, PLANS, SHAPES, TestDefinitions::level, CONFIG);
	}

	private static long living(Village village) {
		return village.citizens.stream().filter(c -> !c.dead).count();
	}

	@Test
	void foundingMatchesThePlan() {
		CivWorldState state = new CivWorldState();

		Kingdom kingdom = found(state);

		assertEquals(3, kingdom.villageIds.size());
		assertEquals(kingdom.villageIds.get(0), kingdom.capitalId);
		assertFalse(kingdom.playerRuled());
		for (int i = 0; i < PLANS.size(); i++) {
			SettlementPlan plan = PLANS.get(i);
			Village village = Villages.byId(state, kingdom.villageIds.get(i)).orElseThrow();
			assertEquals(plan.site().key().text(), village.siteKey);
			assertEquals(plan.bell(), village.centre);
			assertEquals(plan.plots().stream().map(Plot::origin).toList(),
				village.buildings.stream().map(Building::origin).toList());
			assertEquals(plan.plots().stream().map(Plot::definitionId).toList(),
				village.buildings.stream().map(Building::definitionId).toList());
			assertEquals(plan.plots().stream().map(Plot::templateId).toList(),
				village.buildings.stream().map(Building::model).toList());
			assertTrue(village.buildings.stream().allMatch(b -> b.footprint().contains(b.origin())
				|| b.footprint().stream().anyMatch(p -> p.y() == b.origin().y())));
			int houses = (int) plan.plots().stream().filter(p -> p.definitionId().equals(Building.HOUSE)).count();
			assertEquals(3L * houses, living(village));
			assertEquals(Math.round(0.15 * 3 * houses), village.citizens.stream().filter(c -> c.child).count());
			assertEquals(plan.site().capital() ? 600 : 200, village.treasury.balance());
			assertEquals(plan.site().capital() ? 120 : 60, village.stockpile.count(Goods.WOOD));
			assertEquals(5 * CONFIG.foodPerCitizen() * living(village), village.food);
			assertEquals(60, village.approval.value());
			assertTrue(village.autoGrowth);
			assertEquals(plan.site().capital() ? 112 : village.buildings.stream()
				.anyMatch(b -> b.definitionId().equals(Building.TOWN_HALL) && b.level() == 2) ? 96 : 80, village.buildRadius);
			assertTrue(village.stockpile.capacity() > CONFIG.stockpileBaseCapacity());
		}
	}

	@Test
	void eachGatehouseOfTheWallHasAGateInItsOpening() {
		CivWorldState state = new CivWorldState();
		found(state);
		SettlementPlan plan = PLANS.getFirst();
		List<PlacedTemplate> gatehouses = plan.wall().stream().filter(part -> part.templateId().contains("gate"))
			.map(part -> SHAPES.get(part.templateId(), part.rotation()).at(part.origin())).toList();
		List<Gate> gates = Gates.of(state, state.villages.getFirst().id);

		assertEquals(4, gatehouses.size());
		assertEquals(4, gates.size());
		for (Gate gate : gates) {
			assertEquals(5, gate.width());
			assertEquals(5, gate.height());
			assertFalse(gate.open());
			assertTrue(gatehouses.stream().noneMatch(house -> gate.blocks().stream().anyMatch(house.blocks()::containsKey)),
				"a gate is in the stone of its gatehouse");
			assertEquals(1, gatehouses.stream().filter(house ->
				house.blocks().containsKey(gate.corner().offset(gate.alongX() ? -1 : 0, 0, gate.alongX() ? 0 : -1))).count());
		}
	}

	@Test
	void jobsFollowTheTargets() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = found(state);

		for (Village village : state.villages) {
			int slots = village.buildings.stream().filter(Building::isField).mapToInt(Building::jobSlots).sum();
			boolean capital = village.id == kingdom.capitalId;
			assertEquals(slots, village.citizens.stream().filter(c -> c.job == Job.FARMER).count());
			assertEquals(io.github.suhass3106.civilizations.sim.Staffing.required(village),
				village.citizens.stream().filter(c -> c.job == Job.STAFF).count());
			assertEquals(capital ? 6 : 2, village.citizens.stream().filter(c -> c.job == Job.BUILDER).count());
			assertEquals(village.guaranteedProfessions,
				village.citizens.stream().filter(c -> c.job == Job.TRADER).map(c -> c.profession).toList());
			assertEquals(capital ? 13 : 6, village.guaranteedProfessions.size());
			assertEquals(Math.ceilDiv(living(village), 10),
				village.citizens.stream().filter(c -> c.job == Job.GUARD).count());
		}
		Village capital = Villages.byId(state, kingdom.capitalId).orElseThrow();
		Citizen king = capital.citizens.stream().filter(c -> c.id == kingdom.npcKingId).findFirst().orElseThrow();
		assertTrue(king.livingAdult());
		assertEquals(Job.IDLE, king.job);
	}

	@Test
	void clothesFollowTheBiome() {
		CivWorldState state = new CivWorldState();
		found(state);

		assertTrue(state.villages.get(1).citizens.stream().allMatch(c -> c.variant.equals("minecraft:plains")));
		assertTrue(state.villages.get(2).citizens.stream().allMatch(c -> c.variant.equals("minecraft:snow")));
	}

	@Test
	void everyoneHasAHome() {
		CivWorldState state = new CivWorldState();
		found(state);

		for (Village village : state.villages) {
			assertTrue(village.citizens.stream().allMatch(c -> c.homeBuildingId != null), village.name);
		}
	}

	@Test
	void activationIsIdempotent() {
		CivWorldState state = new CivWorldState();

		Kingdom first = found(state);
		Kingdom second = found(state);

		assertSame(first, second);
		assertEquals(1, state.kingdoms.size());
		assertEquals(3, state.villages.size());
	}

	@Test
	void foodDoesNotFallInAFoundedSettlement() {
		CivWorldState state = new CivWorldState();
		found(state);
		Simulation simulation = new Simulation(CONFIG);

		for (int day = 1; day <= 30; day++) {
			simulation.advance(state, day * Time.DAY);
			for (Village village : state.villages) {
				assertTrue(village.food > 0, village.name + " has no food on day " + day);
				assertTrue(village.approval.value() >= 50, village.name + " is angry on day " + day);
			}
		}
	}

	@Test
	void foundedKingdomRoundTrips() {
		CivWorldState state = new CivWorldState();
		found(state);

		CivWorldState read = StateCodecs.STATE.parse(JsonOps.INSTANCE,
			StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow();

		assertEquals(state, read);
		assertEquals(PLANS.get(1).site().key().text(), read.villages.get(1).siteKey);
	}

	@Test
	void aFoundedCellIsFoundAgain() {
		CivWorldState state = new CivWorldState();
		assertTrue(Founding.founded(state, CELL).isEmpty());

		Kingdom kingdom = found(state);

		assertSame(kingdom, Founding.founded(state, CELL).orElseThrow());
		assertTrue(Founding.founded(state, new SiteKey(2, 0, 0)).isEmpty());
	}

	@Test
	void neighboursNeverShareAColour() {
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) {
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (dx != 0 || dz != 0) {
							assertNotEquals(KingdomNames.colour(x, z), KingdomNames.colour(x + dx, z + dz));
						}
					}
				}
			}
		}
	}

	@Test
	void kingdomNamesDoNotRepeatWhileAnyIsFree() {
		CivWorldState state = new CivWorldState();
		for (int i = 0; i < 60; i++) {
			Kingdoms.create(state, KingdomNames.kingdom(state, 7L), 0);
		}

		assertEquals(60, state.kingdoms.stream().map(k -> k.name).distinct().count());
		assertFalse(KingdomNames.kingdom(state, 7L).isEmpty());
	}
}
