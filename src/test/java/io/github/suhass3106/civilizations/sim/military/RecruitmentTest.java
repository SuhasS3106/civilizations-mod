package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecruitmentTest {
	private static final String CAMP = "civilizations:army_camp";
	private static final int CAMP_ID = 900;
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final TopicTree NO_TOPICS = new TopicTree(List.of(), era -> null);

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 100);
	private final Village home = scene.capital(arden);

	private void camp(int soldiers) {
		home.buildings.add(new Building(CAMP_ID, CAMP, 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(CAMP_ID, Effects.camp(soldiers, 20, 0));
		home.buildRadius = 80;
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.WOOD, 1000);
		home.stockpile.add(Goods.METAL, 1000);
	}

	private Recruitment.Result recruit(int count) {
		return Recruitment.order(scene.state, CATALOG, NO_TOPICS, home.id, ArmyScene.SWORDSMAN, count);
	}

	private static String reason(Recruitment.Result result) {
		return assertInstanceOf(Recruitment.Refused.class, result).reasonKey();
	}

	private long soldiers() {
		return home.citizens.stream().filter(Citizen::soldier).count();
	}

	@Test
	void recruitLeavesTheJob() {
		camp(20);
		home.citizens.forEach(citizen -> citizen.job = Job.FARMER);
		assertInstanceOf(Recruitment.Accepted.class, recruit(5));
		assertEquals(5, soldiers());
		assertEquals(95, home.citizens.stream().filter(c -> c.job == Job.FARMER).count());
		assertEquals(985, home.stockpile.count(Goods.METAL));
	}

	@Test
	void limitIs24PercentOfTheCitizens() {
		camp(60);
		assertEquals(Recruitment.TOO_MANY, reason(recruit(25)));
		assertInstanceOf(Recruitment.Accepted.class, recruit(24));
	}

	@Test
	void campLimitsTheSoldiers() {
		assertEquals(Recruitment.NO_CAMP, reason(recruit(1)));
		camp(20);
		assertEquals(Recruitment.CAMP_FULL, reason(recruit(21)));
	}

	@Test
	void recruitsNeedTheGoods() {
		camp(20);
		home.stockpile.remove(Goods.METAL, 1000);
		assertEquals(Recruitment.NO_GOODS, reason(recruit(5)));
	}

	@Test
	void trainingNeedsTwoDays() {
		camp(20);
		recruit(14);
		Recruitment.daily(scene.state, CATALOG);
		assertTrue(scene.state.military.armies.isEmpty());
		assertEquals(14, soldiers());
		Recruitment.daily(scene.state, CATALOG);
		Army army = scene.state.military.armies.getFirst();
		assertEquals(List.of(12, 2), army.squads.stream().map(squad -> squad.members.size()).toList());
		assertTrue(scene.state.military.training.isEmpty());
	}

	@Test
	void newRecruitsFillTheSquadAtHome() {
		camp(20);
		recruit(5);
		Recruitment.daily(scene.state, CATALOG);
		Recruitment.daily(scene.state, CATALOG);
		recruit(4);
		Recruitment.daily(scene.state, CATALOG);
		Recruitment.daily(scene.state, CATALOG);
		assertEquals(1, scene.state.military.armies.size());
		assertEquals(9, scene.state.military.armies.getFirst().squads.getFirst().members.size());
	}

	@Test
	void lostCampSendsRecruitsHome() {
		camp(20);
		recruit(5);
		home.buildings.clear();
		home.buildingEffects.clear();
		Recruitment.daily(scene.state, CATALOG);
		assertEquals(0, soldiers());
		assertEquals(1000, home.stockpile.count(Goods.METAL));
		assertTrue(scene.state.military.training.isEmpty());
	}

	@Test
	void woundedSoldierHealsInACamp() {
		camp(20);
		Squad squad = scene.squad(arden, 5);
		Soldier inside = squad.members.getFirst();
		Soldier outside = squad.members.getLast();
		for (Soldier soldier : List.of(inside, outside)) {
			soldier.healthPart = 0.4;
			soldier.state = SoldierState.WOUNDED;
		}
		inside.position = new Vec3d(home.centre.x(), home.centre.y(), home.centre.z());
		outside.position = new Vec3d(home.centre.x() + 500, 64, 0);
		Healing.daily(scene.state);
		assertEquals(0.6, inside.healthPart, 1e-9);
		assertEquals(SoldierState.READY, inside.state);
		assertEquals(0.4, outside.healthPart, 1e-9);
	}
}
