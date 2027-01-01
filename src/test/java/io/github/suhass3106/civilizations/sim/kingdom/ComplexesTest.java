package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ComplexesTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final int CAMP_ID = 900;

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 100);
	private final Village town = scene.capital(arden);
	private final Village fort = fort();

	private Village fort() {
		Village complex = scene.village(arden, 0);
		complex.kind = VillageKind.COMPLEX;
		complex.parentId = town.id;
		return complex;
	}

	private void camp() {
		fort.buildings.add(new Building(CAMP_ID, "civilizations:army_camp", 1, fort.centre, 0, Set.of(), 0, 0));
		fort.buildingEffects.put(CAMP_ID, Effects.camp(20, 20, 0));
		fort.stockpile.setCapacity(5000);
		town.stockpile.setCapacity(5000);
	}

	private Recruitment.Result recruit(int count) {
		return Recruitment.order(scene.state, TestCatalogs.real(), new TopicTree(List.of(), era -> null), fort.id,
			ArmyScene.SWORDSMAN, count);
	}

	@Test
	void theTownSendsNoMoreWorkersThanTheComplexHasPlaces() {
		fort.jobTargets.put(Job.BUILDER, 3);
		Complexes.daily(scene.state, fort, CONFIG);
		Complexes.daily(scene.state, fort, CONFIG);
		assertEquals(3, fort.citizens.size());
		assertEquals(97, town.citizens.size());
	}

	@Test
	void theTownSendsAFewWorkersEachDay() {
		fort.jobTargets.put(Job.BUILDER, 50);
		Complexes.daily(scene.state, fort, CONFIG);
		assertEquals(CONFIG.complex().movesPerDay(), fort.citizens.size());
	}

	@Test
	void peopleWithAJobStayInTheTown() {
		town.citizens.forEach(citizen -> citizen.job = Job.FARMER);
		Complexes.daily(scene.state, fort, CONFIG);
		assertTrue(fort.citizens.isEmpty());
	}

	@Test
	void theTownSendsFoodButKeepsItsReserve() {
		fort.jobTargets.put(Job.BUILDER, 1);
		town.food = 1_000_000;
		Complexes.daily(scene.state, fort, CONFIG);
		assertTrue(fort.food > 0);
		assertEquals(1_000_000, town.food + fort.food);
		fort.food = 0;
		town.food = 1;
		Complexes.daily(scene.state, fort, CONFIG);
		assertEquals(0, fort.food);
	}

	@Test
	void aTownIsNoComplex() {
		Village second = scene.village(arden, 0);
		Complexes.daily(scene.state, second, CONFIG);
		assertTrue(second.citizens.isEmpty());
		assertSame(second, Complexes.home(scene.state, second));
		assertSame(town, Complexes.home(scene.state, fort));
	}

	@Test
	void recruitsAndTheirGoodsComeFromTheTown() {
		camp();
		town.stockpile.add(Goods.WOOD, 1000);
		town.stockpile.add(Goods.METAL, 1000);
		assertInstanceOf(Recruitment.Accepted.class, recruit(5));
		assertEquals(95, town.citizens.size());
		assertEquals(5, fort.citizens.stream().filter(Citizen::soldier).count());
		assertEquals(985, town.stockpile.count(Goods.METAL));
		assertEquals(0, fort.stockpile.count(Goods.METAL));
	}

	@Test
	void theTownPaysForALargerComplex() {
		fort.buildRadius = CONFIG.complex().radius();
		town.stockpile.setCapacity(5000);
		town.stockpile.add(Goods.STEEL, 100);
		town.treasury.deposit(1500);
		assertTrue(Complexes.enlarge(scene.state, fort, CONFIG.complex()).isPresent());
		for (int id = 1; id <= 3; id++) {
			fort.buildings.add(new Building(id, "civilizations:bunkhouse", 1, fort.centre, 0, Set.of(), 0, 0));
		}
		assertTrue(Complexes.enlarge(scene.state, fort, CONFIG.complex()).isEmpty());
		assertEquals(CONFIG.complex().enlargedRadius(), fort.buildRadius);
		assertEquals(0, town.stockpile.count(Goods.STEEL));
		assertTrue(Complexes.enlarge(scene.state, fort, CONFIG.complex()).isPresent());
	}

	@Test
	void removalSendsPeopleGoodsAndVehiclesToTheTown() {
		for (int i = 0; i < 4; i++) {
			fort.citizens.add(new Citizen(fort.newId(), "S" + i, false, false));
		}
		Army army = Armies.create(scene.state, arden.id, "Fort army");
		army.homeVillageId = fort.id;
		Squad squad = Armies.addSquad(scene.state, army, ArmyScene.SWORDSMAN, Vec3d.ZERO);
		fort.citizens.forEach(citizen -> Armies.enlist(scene.state, squad.id, new SoldierId(fort.id, citizen.id),
			ArmyScene.SWORDSMAN).orElseThrow());
		Craft tank = new Craft(scene.state.military.newId(), "Tank", "tank", arden.id, CraftMotion.at(Vec3d.ZERO, 0));
		tank.homeVillageId = fort.id;
		tank.crew.put("driver", squad.members.getFirst().id);
		scene.state.military.crafts.add(tank);
		fort.stockpile.setCapacity(100);
		fort.stockpile.add(Goods.STEEL, 7);
		fort.food = 9;
		long food = town.food;

		assertTrue(Complexes.remove(scene.state, fort).isEmpty());

		assertEquals(List.of(town.id), arden.villageIds);
		assertEquals(104, town.citizens.size());
		assertEquals(4, squad.members.size());
		assertTrue(squad.members.stream().allMatch(soldier -> soldier.id.villageId() == town.id));
		assertEquals(4, town.citizens.stream().filter(Citizen::soldier).count());
		assertEquals(squad.members.getFirst().id, tank.crew.get("driver"));
		assertEquals(town.id, tank.homeVillageId);
		assertEquals(town.id, army.homeVillageId);
		assertEquals(7, town.stockpile.count(Goods.STEEL));
		assertEquals(food + 9, town.food);
	}

	@Test
	void theWinnerGetsOnlyVehiclesThatStandInTheComplex() {
		Kingdom brack = scene.kingdom("Brack", 20);
		fort.buildRadius = CONFIG.complex().radius();
		Craft parked = craft(fort.centre.middle());
		Craft away = craft(town.centre.middle());
		Occupation.capture(scene.state, new TopicTree(List.of(), era -> null), brack, fort, 0);
		assertTrue(brack.villageIds.contains(fort.id));
		assertEquals(brack.id, parked.kingdomId);
		assertEquals(arden.id, away.kingdomId);
		assertEquals(scene.capital(brack).id, fort.parentId);
		assertTrue(scene.state.military.records.holdings.isEmpty());
	}

	private Craft craft(Vec3d place) {
		Craft craft = new Craft(scene.state.military.newId(), "Tank", "tank", arden.id, CraftMotion.at(place, 0));
		craft.homeVillageId = fort.id;
		scene.state.military.crafts.add(craft);
		return craft;
	}

	@Test
	void theComplexUsesItsOwnGoodsFirst() {
		camp();
		fort.stockpile.add(Goods.METAL, 6);
		town.stockpile.add(Goods.METAL, 10);
		assertFalse(Complexes.gather(scene.state, fort, Map.of(Goods.METAL, 17), 1));
		assertEquals(10, town.stockpile.count(Goods.METAL));
		assertTrue(Complexes.gather(scene.state, fort, Map.of(Goods.METAL, 4), 2));
		assertEquals(8, fort.stockpile.count(Goods.METAL));
		assertEquals(8, town.stockpile.count(Goods.METAL));
	}
}
