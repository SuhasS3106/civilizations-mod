package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Production;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SiegeCraftTest {
	private static final String RAM = "civilizations:ram";
	private static final String CATAPULT = "civilizations:catapult";
	private static final int WORKSHOP = 900;
	private static final int WORKERS = 4;
	private static final int SECOND = 20;
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final TopicTree NO_TOPICS = new TopicTree(List.of(), era -> null);

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 60);
	private final Village home = scene.capital(arden);

	private void workshop() {
		home.buildings.add(new Building(WORKSHOP, Building.SIEGE_WORKSHOP, 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(WORKSHOP, new Effects(0, 0, 0, 0, false, 0, WORKERS, null, 0, 0, 0, 0, 12, 0, 0, 3));
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.METAL, 100);
		home.stockpile.add(Goods.WOOD, 500);
		home.citizens.stream().filter(Citizen::civilianAdult).limit(WORKERS).forEach(citizen -> {
			citizen.job = Job.STAFF;
			citizen.workplaceId = WORKSHOP;
		});
	}

	private Optional<String> order(String unit) {
		return CraftBuilding.order(scene.state, CATALOG, NO_TOPICS, arden, unit);
	}

	private void days(int count) {
		for (int day = 0; day < count; day++) {
			Production.daily(scene.state, CATALOG);
			Recruitment.daily(scene.state, CATALOG);
		}
	}

	private Craft only() {
		assertEquals(1, scene.state.military.crafts.size());
		return scene.state.military.crafts.getFirst();
	}

	@Test
	void oneOrderGivesARamWithItsCrew() {
		workshop();
		assertEquals(Optional.empty(), order(RAM));
		days(3);
		CraftLife.step(scene.state, CATALOG, SECOND);
		assertEquals(Set.of("driver", "gunner", "pusher"), only().crew.keySet());
	}

	@Test
	void theCrewCostsNoSecondSetOfGoods() {
		workshop();
		order(RAM);
		assertEquals(440, home.stockpile.count(Goods.WOOD));
	}

	@Test
	void aTownWithoutAWorkshopBuildsNothing() {
		assertEquals(Optional.of(Production.NO_WORKSHOP), order(RAM));
	}

	@Test
	void aNewCatapultHasItsStones() {
		workshop();
		order(CATAPULT);
		days(4);
		assertEquals(40, only().heavyAmmunition);
		only().heavyAmmunition = 3;
		CraftLife.daily(scene.state, CATALOG);
		assertEquals(40, only().heavyAmmunition);
	}

	@Test
	void theCrewPullsTheRamBehindIt() {
		workshop();
		order(RAM);
		days(3);
		CraftLife.step(scene.state, CATALOG, SECOND);
		Vec3d far = only().motion.position().add(new Vec3d(20, 0, 0));
		only().crew.values().forEach(id -> Armies.soldier(scene.state, id).orElseThrow().position = far);
		CraftLife.step(scene.state, CATALOG, SECOND);
		assertEquals(3.5, far.subtract(only().motion.position()).horizontalLength(), 1e-9);
	}

	@Test
	void aSteeredRamDoesNotFollowItsCrew() {
		workshop();
		order(RAM);
		days(3);
		CraftLife.step(scene.state, CATALOG, SECOND);
		Vec3d before = only().motion.position();
		only().steered = true;
		only().crew.values().forEach(id ->
			Armies.soldier(scene.state, id).orElseThrow().position = before.add(new Vec3d(20, 0, 0)));
		CraftLife.step(scene.state, CATALOG, SECOND);
		assertEquals(before, only().motion.position());
	}

	@Test
	void aKingOrdersOneRamAndOneCatapult() {
		workshop();
		for (int day = 0; day < 10; day++) {
			CraftBuilding.kingDaily(scene.state, CATALOG, NO_TOPICS, arden);
			days(1);
		}
		assertTrue(scene.state.military.crafts.stream().map(craft -> craft.typeId).toList()
			.containsAll(List.of(RAM, CATAPULT)));
	}
}
