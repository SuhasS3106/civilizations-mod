package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyLife;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CraftLifeTest {
	private static final String TANK = "testpack:test_tank";
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });
	private static final int SECOND = 20;
	private static final double EXACT = 1e-9;

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom arden = scene.kingdom("Arden", 40);
	private final Kingdom brenn = scene.kingdom("Brenn", 40);
	private final Village home = scene.capital(arden);
	private final Craft tank = tank();

	private Craft tank() {
		Craft craft = new Craft(scene.state.military.newId(), "Tank", TANK, arden.id, CraftMotion.at(ArmyScene.PLACE, 0));
		craft.homeVillageId = home.id;
		scene.state.military.crafts.add(craft);
		home.stockpile.setCapacity(5000);
		return craft;
	}

	private Squad squad(Kingdom kingdom, int soldiers, Vec3d place) {
		Squad squad = scene.squad(kingdom, soldiers);
		squad.members.forEach(soldier -> soldier.position = place);
		return squad;
	}

	private Army armyOf(Squad squad) {
		return Armies.ofSquad(scene.state, squad.id).orElseThrow();
	}

	private void steps(int count) {
		for (int i = 0; i < count; i++) {
			ArmyLife.step(scene.state, BattleScene.RULES, 0, SECOND);
		}
	}

	private void days(int count) {
		for (int i = 0; i < count; i++) {
			CraftLife.daily(scene.state, CATALOG);
		}
	}

	private void board(Squad squad, int soldiers) {
		for (int i = 0; i < soldiers; i++) {
			Crew.board(scene.state, CATALOG, tank.id, squad.members.get(i).id).orElseThrow();
		}
	}

	private void ruledByAPlayer() {
		arden.rulers.add(new PlayerRef(new UUID(1, 2)));
	}

	private void war() {
		Wars.declare(scene.state, brenn, arden, "test", 0);
	}

	@Test
	void seatsFillInTheOrderDriverGunnerPassenger() {
		Squad squad = squad(arden, 4, ArmyScene.PLACE);
		board(squad, 3);
		List<SoldierId> ids = squad.members.stream().map(soldier -> soldier.id).toList();
		assertEquals(Map.of("driver", ids.get(0), "gunner", ids.get(1), "loader", ids.get(2)), tank.crew);
		assertEquals(List.of(tank.id), squad.crafts);
		assertTrue(Crew.board(scene.state, CATALOG, tank.id, ids.get(3)).isEmpty());
	}

	@Test
	void theNextSoldierDrivesWhenTheDriverLeaves() {
		Squad squad = squad(arden, 2, ArmyScene.PLACE);
		board(squad, 2);
		assertTrue(Crew.leave(scene.state, CATALOG, squad.members.get(0).id));
		assertEquals(Map.of("driver", squad.members.get(1).id), tank.crew);
	}

	@Test
	void aSoldierDoesNotTakeTheSeatOfAPlayer() {
		Squad squad = squad(arden, 2, ArmyScene.PLACE);
		SoldierId gunner = squad.members.get(0).id;
		tank.playerSeats = Set.of("driver");
		tank.crew.put("gunner", gunner);
		squad.crafts.add(tank.id);
		steps(1);
		assertEquals(gunner, tank.crew.get("gunner"));
		assertFalse(tank.crew.containsKey("driver"));
		assertEquals(Optional.of("loader"), Crew.board(scene.state, CATALOG, tank.id, squad.members.get(1).id));
	}

	@Test
	void anEnemyCannotBoard() {
		Squad enemy = squad(brenn, 2, ArmyScene.PLACE);
		assertTrue(Crew.board(scene.state, CATALOG, tank.id, enemy.members.getFirst().id).isEmpty());
	}

	@Test
	void aCrewSquadBoardsItsCraft() {
		Army army = Armies.create(scene.state, arden.id, "Crew");
		Squad crew = Armies.addSquad(scene.state, army, TANK, ArmyScene.PLACE);
		for (int i = 0; i < 2; i++) {
			Armies.enlist(scene.state, crew.id, scene.id(home, i), TANK).orElseThrow().position = ArmyScene.PLACE;
		}
		steps(1);
		assertEquals(Set.of("driver", "gunner"), tank.crew.keySet());
	}

	@Test
	void emptyCraftIsCapturedAfterTenSeconds() {
		war();
		Squad enemy = squad(brenn, 3, ArmyScene.PLACE);
		steps(9);
		assertEquals(arden.id, tank.kingdomId);
		steps(1);
		assertEquals(brenn.id, tank.kingdomId);
		assertEquals(2, tank.crew.size());
		assertEquals(List.of(tank.id), enemy.crafts);
	}

	@Test
	void craftWithACrewOrAGuardIsNotCaptured() {
		war();
		squad(brenn, 3, ArmyScene.PLACE);
		Squad own = squad(arden, 2, ArmyScene.PLACE);
		steps(20);
		assertEquals(arden.id, tank.kingdomId);
		board(own, 1);
		steps(20);
		assertEquals(arden.id, tank.kingdomId);
		assertNull(tank.capture);
	}

	@Test
	void craftIsNotCapturedInPeace() {
		squad(brenn, 3, ArmyScene.PLACE);
		steps(20);
		assertEquals(arden.id, tank.kingdomId);
	}

	@Test
	void fieldRepairStopsAt30Percent() {
		home.stockpile.add(Goods.METAL, 10);
		Vec3d nearHome = new Vec3d(home.centre.x(), 64, home.centre.z());
		tank.motion = CraftMotion.at(nearHome, 0);
		tank.partHealth.put("engine", 0.0);
		board(squad(arden, 2, nearHome), 2);
		steps(60);
		assertEquals(0.15, tank.partHealth.get("engine"), EXACT);
		steps(200);
		assertEquals(Repair.FIELD_LIMIT, tank.partHealth.get("engine"), EXACT);
		assertEquals(8, home.stockpile.count(Goods.METAL));
	}

	@Test
	void fieldRepairDoesNotTakeMetalFromAFarHome() {
		home.stockpile.add(Goods.METAL, 10);
		Vec3d farAway = new Vec3d(home.centre.x() + 500, 64, home.centre.z());
		tank.motion = CraftMotion.at(farAway, 0);
		tank.partHealth.put("engine", 0.0);
		board(squad(arden, 2, farAway), 2);
		steps(60);
		assertEquals(0.0, tank.partHealth.get("engine"), EXACT);
		assertEquals(10, home.stockpile.count(Goods.METAL));
	}

	@Test
	void fieldRepairOfABrokenPartNeedsMetalAndACrew() {
		tank.partHealth.put("engine", 0.0);
		board(squad(arden, 2, ArmyScene.PLACE), 2);
		steps(20);
		assertEquals(0, tank.partHealth.get("engine"));
		tank.crew.clear();
		home.stockpile.add(Goods.METAL, 10);
		steps(20);
		assertEquals(0, tank.partHealth.get("engine"));
	}

	@Test
	void theWorkshopRepairsEverything() {
		home.buildings.add(new Building(900, "testpack:works", 1, home.centre, 0, Set.of(), 0, 0));
		home.stockpile.add(Goods.METAL, 100);
		tank.motion = CraftMotion.at(new Vec3d(home.centre.x(), 64, home.centre.z()), 0);
		tank.partHealth.put("body", 0.5);
		Repair.daily(scene.state, CATALOG.unit(TANK).orElseThrow(), tank);
		assertEquals(0.75, tank.partHealth.get("body"), EXACT);
		assertEquals(96, home.stockpile.count(Goods.METAL));
	}

	@Test
	void craftGoesWithItsDriver() {
		Squad squad = squad(arden, 2, ArmyScene.PLACE);
		board(squad, 2);
		Army army = armyOf(squad);
		Marches.start(scene.state, army.id, March.straight(ArmyScene.PLACE, new Vec3d(900, 64, 10), 1),
			Order.Giver.NOBODY);
		steps(10);
		assertEquals(squad.members.getFirst().position, tank.motion.position());
		assertTrue(tank.motion.speed() > 0);
	}

	@Test
	void armyLeavesACraftWithABrokenEngineBehind() {
		Squad squad = squad(arden, 2, ArmyScene.PLACE);
		board(squad, 2);
		tank.partHealth.put("engine", 0.0);
		Marches.start(scene.state, armyOf(squad).id, March.straight(ArmyScene.PLACE, new Vec3d(900, 64, 10), 1),
			Order.Giver.NOBODY);
		steps(10);
		assertTrue(tank.crew.isEmpty());
		assertEquals(ArmyScene.PLACE, tank.motion.position());
	}

	@Test
	void unpaidUpkeepLowersTheCondition() {
		ruledByAPlayer();
		days(3);
		assertEquals(0.7, tank.care.condition(), EXACT);
		assertEquals(0.85, CraftParts.speedFactor(tank), EXACT);
		days(20);
		assertEquals(0, tank.care.condition());
		assertEquals(List.of(tank), scene.state.military.crafts);
	}

	@Test
	void upkeepTakesGoodsAndCrowns() {
		ruledByAPlayer();
		home.stockpile.add(Goods.METAL, 100);
		WarChest.deposit(scene.state, arden.id, 100);
		days(10);
		assertEquals(80, home.stockpile.count(Goods.METAL));
		assertEquals(70, WarChest.balance(scene.state, arden.id));
		assertEquals(1, tank.care.condition());
	}

	@Test
	void reserveCostsTwentyPercent() {
		ruledByAPlayer();
		home.stockpile.add(Goods.METAL, 100);
		WarChest.deposit(scene.state, arden.id, 100);
		board(squad(arden, 2, ArmyScene.PLACE), 2);
		assertTrue(CraftReserve.put(scene.state, tank));
		assertTrue(tank.crew.isEmpty());
		days(10);
		assertEquals(96, home.stockpile.count(Goods.METAL));
		assertEquals(94, WarChest.balance(scene.state, arden.id));
	}

	@Test
	void reserveNeedsOneDayToBeReady() {
		Squad squad = squad(arden, 2, ArmyScene.PLACE);
		CraftReserve.put(scene.state, tank);
		assertTrue(Crew.board(scene.state, CATALOG, tank.id, squad.members.getFirst().id).isEmpty());
		assertTrue(CraftReserve.wake(tank));
		steps(1199);
		assertFalse(tank.care.isReady());
		steps(1);
		assertTrue(tank.care.isReady());
		board(squad, 2);
	}

	@Test
	void craftInUseStaysOutOfTheReserve() {
		Squad squad = squad(arden, 2, ArmyScene.PLACE);
		board(squad, 2);
		Army army = armyOf(squad);
		Marches.start(scene.state, army.id, March.straight(ArmyScene.PLACE, ArmyScene.PLACE.add(new Vec3d(500, 0, 0)), 1),
			Order.Giver.NOBODY);
		assertEquals(Optional.of(CraftReserve.IN_USE), CraftReserve.refusal(scene.state, tank));
		Marches.stop(army);
		tank.steered = true;
		assertEquals(Optional.of(CraftReserve.IN_USE), CraftReserve.refusal(scene.state, tank));
		tank.steered = false;
		assertTrue(CraftReserve.put(scene.state, tank));
		assertEquals(Optional.of(CraftReserve.IN_RESERVE), CraftReserve.refusal(scene.state, tank));
	}

	@Test
	void kingWithoutAPlayerUsesTheReserveInPeace() {
		days(1);
		assertTrue(tank.care.inReserve());
		war();
		assertFalse(CraftReserve.put(scene.state, tank));
		days(1);
		assertFalse(tank.care.inReserve());
	}
}
