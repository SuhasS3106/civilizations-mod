package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.Link.Shipment;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.economy.LinkStep;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SiegesTest {
	private static final long DAY = 24_000;
	private static final SimConfig CONFIG = SimConfig.defaults();

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 60);
	private final Kingdom brenn = scene.kingdom("Brenn", 60);
	private final Village town = scene.village(brenn, 20);
	private long day = 1;

	@BeforeEach
	void war() {
		Wars.declare(state, arden, brenn, "test", 0);
	}

	private Army army(Kingdom kingdom, int soldiers, Vec3d place) {
		Squad squad = scene.squad(kingdom, soldiers);
		squad.members.forEach(soldier -> soldier.position = place);
		return state.military.armies.getLast();
	}

	private Vec3d ring() {
		return Sieges.camp(town, new Vec3d(0, 64, 0));
	}

	private void days(int count) {
		for (int i = 0; i < count; i++) {
			Sieges.daily(state, TopicTree.EMPTY, CONFIG, day++ * DAY);
		}
	}

	@Test
	void hungryTownSurrendersAfterFourDays() {
		army(arden, 12, ring());
		days(1);
		assertTrue(Sieges.isClosed(state, town.id));
		days(3);
		assertTrue(brenn.villageIds.contains(town.id));
		days(1);
		assertTrue(arden.villageIds.contains(town.id));
		assertFalse(Sieges.isClosed(state, town.id));
	}

	@Test
	void onlyTheBesiegerHearsThatTheSiegeStarted() {
		arden.rulers.add(new PlayerRef(new UUID(0, 1)));
		brenn.rulers.add(new PlayerRef(new UUID(0, 2)));
		army(arden, 12, ring());
		days(1);
		assertTrue(arden.pendingNotices.stream().anyMatch(notice -> notice.contains(Sieges.STARTED)));
		assertTrue(brenn.pendingNotices.stream().noneMatch(notice -> notice.contains(Sieges.STARTED)));
	}

	@Test
	void storedFoodMakesTheSiegeLongerUpToTenDays() {
		town.food = 7 * DailyStep.foodConsumption(town, CONFIG);
		assertEquals(7, Sieges.lasts(town, CONFIG));
		town.food = 100 * DailyStep.foodConsumption(town, CONFIG);
		assertEquals(10, Sieges.lasts(town, CONFIG));
	}

	@Test
	void smallArmyDoesNotCloseTheRing() {
		army(arden, Sieges.SMALLEST_RING - 1, ring());
		days(1);
		assertFalse(Sieges.isClosed(state, town.id));
	}

	@Test
	void relievingArmyBreaksTheSiege() {
		army(arden, 12, ring());
		days(2);
		army(brenn, 5, ring());
		days(1);
		assertFalse(Sieges.isClosed(state, town.id));
	}

	@Test
	void closedRoadBringsNoGoods() {
		town.stockpile.setCapacity(1000);
		Link link = new Link(brenn.capitalId, town.id, LinkKind.ROAD, LinkState.WORKING, 10);
		link.shipments.add(new Shipment(Goods.WOOD, 20, 5));
		state.links.add(link);
		army(arden, 12, ring());
		days(1);
		LinkStep.run(state, 0, 20);
		assertEquals(0, town.stockpile.count(Goods.WOOD));
		state.military.records.sieges.clear();
		LinkStep.run(state, 20, 40);
		assertEquals(20, town.stockpile.count(Goods.WOOD));
	}

	@Test
	void factoriesWorkAt25PercentForFiveDays() {
		Occupation.capture(state, TopicTree.EMPTY, arden, town, 10 * DAY);
		assertEquals(0.25, Occupation.factoryShare(state, town, 15));
		assertEquals(0.5, Occupation.factoryShare(state, town, 16));
		town.approval.set(50);
		assertEquals(1, Occupation.factoryShare(state, town, 17));
		assertEquals(1, Occupation.factoryShare(state, scene.capital(arden), 17));
	}

	@Test
	void kingBesiegesATownThatIsTooStrongToStorm() {
		Army attackers = army(arden, 12, TownHallClock.hallPlace(scene.capital(arden)));
		army(brenn, 12, TownHallClock.hallPlace(scene.capital(brenn)));
		scene.capital(brenn).food = 0;
		kingsDecide();
		double distance = TownHallClock.hallPlace(scene.capital(brenn)).subtract(attackers.march.end())
			.horizontalLength();
		assertEquals(scene.capital(brenn).buildRadius + Sieges.CAMP_DISTANCE, distance, 1);
	}

	@Test
	void kingDoesNotBesiegeATownWithMoreFoodThanTheArmyCanWait() {
		Army attackers = army(arden, 12, TownHallClock.hallPlace(scene.capital(arden)));
		army(brenn, 12, TownHallClock.hallPlace(scene.capital(brenn)));
		scene.capital(brenn).food = 100 * DailyStep.foodConsumption(scene.capital(brenn), CONFIG);
		kingsDecide();
		assertNull(attackers.march);
	}

	private void kingsDecide() {
		KingWar.daily(state, CONFIG, TestCatalogs.real(), TopicTree.EMPTY, PlayerPlaces.NOBODY, RoutePlanner.STRAIGHT,
			50);
	}
}
