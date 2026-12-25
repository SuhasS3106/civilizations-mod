package io.github.suhass3106.civilizations.sim.military.portal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.news.Messages;
import io.github.suhass3106.civilizations.sim.military.news.NewsRoute;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NetherJourneyTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final Optional<RoadSize> SIZE = Optional.of(NetherRoadTest.SIZE);
	private static final int STEP = 20;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 20);
	private final Village capital = scene.capital(arden);
	private final Village town = scene.village(arden, 10);

	NetherJourneyTest() {
		arden.rulers.add(new PlayerRef(new UUID(0, 1)));
		town.centre = new Pos(capital.centre.x() + 3000, 64, 1000);
		town.citizens.getFirst().job = Job.BUILDER;
		capital.citizens.getFirst().job = Job.BUILDER;
		PlaytestSwitch.NPC_PORTALS.set(state, "building");
	}

	private void portalBuilding(Village village) {
		village.buildings.add(new Building(village.newId(), Building.PORTAL_BUILDING, 1, village.centre.offset(20, 0, 0), 0,
			Set.of(), 0, 0));
	}

	private void research(String... topics) {
		state.military.research.computeIfAbsent(arden.id, id -> new ResearchState()).finished.addAll(List.of(topics));
	}

	private PortalLink openRoad() {
		research(PortalLinks.MESSENGERS, PortalLinks.ARMIES);
		portalBuilding(capital);
		portalBuilding(town);
		for (int day = 0; day < 60; day++) {
			PortalLinks.daily(state, SIZE);
		}
		PortalLink link = state.military.portalLinks.getFirst();
		assertTrue(link.isOpen());
		return link;
	}

	private Army army() {
		Squad squad = scene.squad(arden, 8);
		squad.members.forEach(soldier -> soldier.position = NewsRoute.middle(capital));
		return state.military.armies.getFirst();
	}

	private March route(Army army) {
		March[] found = new March[1];
		RoutePlanner.STRAIGHT.plan(state, army, NewsRoute.middle(capital), NewsRoute.middle(town), march -> found[0] = march);
		return found[0];
	}

	private void walkUntilInTheNether(Army army) {
		for (int i = 0; i < 1000 && !Marches.inTheNether(army); i++) {
			Marches.advance(state, CATALOG, STEP);
		}
		assertTrue(Marches.inTheNether(army));
	}

	private Message send() {
		return Messages.send(state, CATALOG, arden.id, 0, NewsRoute.middle(town), "battle_won", List.of("Brenn"), 0).orElseThrow();
	}

	@Test
	void switchBuildingPermitsOnlyThePortalBuilding() {
		state.military.ruinedPortals.put(town.id, new Pos(1, 64, 1));
		assertTrue(PortalLinks.portal(state, town).isEmpty());
		portalBuilding(town);
		assertEquals(Optional.of(town.centre.offset(20, 0, 0)), PortalLinks.portal(state, town));
	}

	@Test
	void switchRuinedPermitsOnlyRepairedRuins() {
		PlaytestSwitch.NPC_PORTALS.set(state, "ruined");
		portalBuilding(town);
		assertTrue(PortalLinks.portal(state, town).isEmpty());
		state.military.ruinedPortals.put(town.id, new Pos(1, 64, 1));
		assertEquals(Optional.of(new Pos(1, 64, 1)), PortalLinks.portal(state, town));
	}

	@Test
	void buildersFinishTheRoadInDays() {
		research(PortalLinks.MESSENGERS);
		portalBuilding(capital);
		portalBuilding(town);
		PortalLinks.daily(state, SIZE);
		PortalLink link = state.military.portalLinks.getFirst();
		assertEquals(2 * PortalLinks.PARTS_PER_BUILDER, link.finishedParts);
		assertFalse(link.isOpen());
	}

	@Test
	void kingdomWithoutTheTopicGetsNoRoad() {
		portalBuilding(capital);
		portalBuilding(town);
		PortalLinks.daily(state, SIZE);
		assertTrue(state.military.portalLinks.isEmpty());
	}

	@Test
	void closedNetherMeansNoLink() {
		openRoad();
		PortalLinks.daily(state, Optional.empty());
		assertTrue(state.military.portalLinks.isEmpty());
		assertTrue(route(army()).gates().isEmpty());
	}

	@Test
	void lostTownLosesTheRoad() {
		openRoad();
		Kingdom brenn = scene.kingdom("Brenn", 5);
		arden.villageIds.remove(Integer.valueOf(town.id));
		Kingdoms.addVillage(state, brenn, town);
		PortalLinks.daily(state, SIZE);
		assertTrue(state.military.portalLinks.isEmpty());
	}

	@Test
	void routeUsesTheRoadWhenItIsFaster() {
		Army army = army();
		double land = route(army).time();
		openRoad();
		March march = route(army);
		assertEquals(2, march.gates().size());
		assertTrue(march.time() < land / 4, march.time() + " against " + land);
	}

	@Test
	void shortWayStaysInTheOverworld() {
		town.centre = capital.centre.offset(30, 0, 0);
		openRoad();
		assertTrue(route(army()).gates().isEmpty());
	}

	@Test
	void messengerNeedsTheFirstTopicAndArmyTheSecond() {
		openRoad();
		state.military.research.get(arden.id).finished.remove(PortalLinks.ARMIES);
		assertTrue(route(army()).gates().isEmpty());
		assertEquals(2, send().march().gates().size());
		state.military.research.get(arden.id).finished.clear();
		assertTrue(send().march().gates().isEmpty());
	}

	@Test
	void craftCannotUseTheRoad() {
		openRoad();
		Army army = army();
		army.squads.getFirst().crafts.add(99);
		assertTrue(route(army).gates().isEmpty());
	}

	private Craft craft(Army army, String type) {
		Craft craft = new Craft(state.military.newId(), type, type, arden.id,
			CraftMotion.at(NewsRoute.middle(capital), 0));
		craft.crew.put("driver", army.squads.getFirst().members.getFirst().id);
		army.squads.getFirst().crafts.add(craft.id);
		state.military.crafts.add(craft);
		return craft;
	}

	private Optional<Passage> passage(Army army) {
		return RoutePlanner.passage(state, army, craft -> Supply.isWagon(CATALOG, craft), NewsRoute.middle(capital),
			NewsRoute.middle(town));
	}

	@Test
	void onlyAWagonFitsThroughAPortal() {
		openRoad();
		Army army = army();
		craft(army, "civilizations:supply_wagon");
		assertTrue(passage(army).isPresent());
		craft(army, "civilizations:ram");
		assertTrue(passage(army).isEmpty());
	}

	@Test
	void wagonGoesThroughTheNetherWithItsArmy() {
		openRoad();
		Army army = army();
		March march = route(army);
		Craft wagon = craft(army, "civilizations:supply_wagon");
		Marches.start(state, army.id, march, Order.Giver.NOBODY);
		walkUntilInTheNether(army);
		CraftLife.step(state, CATALOG, STEP);
		assertTrue(wagon.stowed);
		for (int i = 0; i < 2000 && army.march != null; i++) {
			Marches.advance(state, CATALOG, STEP);
			CraftLife.step(state, CATALOG, STEP);
		}
		assertNull(army.march);
		assertFalse(wagon.stowed);
		assertTrue(wagon.motion.position().subtract(NewsRoute.middle(town)).horizontalLength() < 20);
	}

	@Test
	void armyInTheNetherHasThePlaceOfItsPortal() {
		PortalLink link = openRoad();
		Army army = army();
		Marches.start(state, army.id, route(army), Order.Giver.NOBODY);
		walkUntilInTheNether(army);
		Vec3d entrance = new Vec3d(link.firstPortal.x() + 0.5, link.firstPortal.y(), link.firstPortal.z() + 0.5);
		army.squads.getFirst().members.forEach(soldier -> assertEquals(entrance, soldier.position));
	}

	@Test
	void armyArrives() {
		openRoad();
		Army army = army();
		March march = route(army);
		Marches.start(state, army.id, march, Order.Giver.NOBODY);
		for (int i = 0; i < 2000 && army.march != null; i++) {
			Marches.advance(state, CATALOG, STEP);
		}
		assertNull(army.march);
		army.squads.getFirst().members.forEach(soldier ->
			assertTrue(soldier.position.subtract(NewsRoute.middle(town)).horizontalLength() < 10));
	}

	@Test
	void brokenRoadStopsTheJourneyWithAReason() {
		PortalLink link = openRoad();
		Army army = army();
		Marches.start(state, army.id, route(army), Order.Giver.NOBODY);
		walkUntilInTheNether(army);
		link.broken.add(4);
		double done = army.march.done();
		Marches.advance(state, CATALOG, STEP);
		assertEquals(done, army.march.done());
		assertEquals(SquadReport.cannot(NetherJourney.BLOCKED), army.squads.getFirst().report);
		PortalLinks.daily(state, SIZE);
		Marches.advance(state, CATALOG, STEP);
		assertTrue(army.march.done() > done);
	}

	@Test
	void armyWaitsBeforeAClosedRoad() {
		PortalLink link = openRoad();
		Army army = army();
		Marches.start(state, army.id, route(army), Order.Giver.NOBODY);
		link.broken.add(4);
		for (int i = 0; i < 200; i++) {
			Marches.advance(state, CATALOG, STEP);
		}
		assertFalse(Marches.inTheNether(army));
		assertEquals(SquadReport.cannot(NetherJourney.BLOCKED), army.squads.getFirst().report);
	}

	@Test
	void stoppedArmyLeavesTheNetherFirst() {
		PortalLink link = openRoad();
		Army army = army();
		Marches.start(state, army.id, route(army), Order.Giver.NOBODY);
		walkUntilInTheNether(army);
		Marches.stop(army);
		for (int i = 0; i < 1000 && army.march != null; i++) {
			Marches.advance(state, CATALOG, STEP);
		}
		assertNull(army.march);
		Vec3d exit = new Vec3d(link.secondPortal.x() + 0.5, link.secondPortal.y(), link.secondPortal.z() + 0.5);
		assertTrue(army.squads.getFirst().members.getFirst().position.subtract(exit).horizontalLength() < 3);
	}

	@Test
	void messageArrivesThroughTheNether() {
		openRoad();
		long travel = send().travelTicks();
		for (long tick = STEP; tick <= travel + 2 * STEP; tick += STEP) {
			Messages.advance(state, CATALOG, PlayerPlaces.NOBODY, tick, STEP);
		}
		assertFalse(arden.pendingNotices.isEmpty());
	}
}
