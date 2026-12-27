package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest.Target;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HelpRequestsTest {
	private static final String RIFLEMAN = "civilizations:rifleman";
	private static final String CANNON = "civilizations:cannon";
	private static final double GAP = 40;

	private final BattleScene scene = new BattleScene();
	private final Kingdom ownKing = scene.scene.kingdom("Own", 60);
	private final Kingdom enemyKing = scene.scene.kingdom("Enemy", 60);
	private final Army own = scene.army(ownKing, RIFLEMAN, 10);
	private final Army enemy = scene.army(enemyKing, RIFLEMAN, 10);
	private final Squad asker = own.squads.getFirst();
	private Battle battle;
	private long tick = 20;

	HelpRequestsTest() {
		Wars.declare(scene.state, ownKing, enemyKing, "test", 0);
	}

	private void fight() {
		battle = scene.battle(own, enemy, 0);
		battle.gap = GAP;
		place(enemy.squads.getFirst(), GAP);
	}

	private static void place(Squad squad, double east) {
		squad.members.forEach(soldier -> soldier.position = ArmyScene.PLACE.add(new Vec3d(east, 0, 0)));
	}

	private void suppress(Squad squad) {
		squad.suppression = new Suppression(Suppression.FULL, tick);
	}

	private void step() {
		HelpRequests.step(scene.state, BattleScene.RULES.catalog(), battle, 0, tick);
	}

	private HelpRequest request() {
		assertEquals(1, battle.requests.size());
		return battle.requests.getFirst();
	}

	private Squad gun(double east) {
		Squad gun = scene.craft(own, CANNON, 20);
		place(gun, east);
		craft(gun).motion = CraftMotion.at(ArmyScene.PLACE.add(new Vec3d(east, 0, 0)), 0);
		return gun;
	}

	private Craft craft(Squad squad) {
		return scene.state.military.crafts.stream().filter(craft -> squad.crafts.contains(craft.id)).findFirst()
			.orElseThrow();
	}

	private Craft aircraft(String unit) {
		Craft craft = new Craft(scene.state.military.newId(), unit, unit, ownKing.id,
			CraftMotion.at(ArmyScene.PLACE.add(new Vec3d(0, 90, 0)), 0));
		craft.heavyAmmunition = 40;
		craft.lightAmmunition = 40;
		craft.mission = new Mission(Mission.Kind.SUPPORT, 1, 1, ArmyScene.PLACE, Manoeuvre.CRUISE, 0, 0);
		scene.state.military.crafts.add(craft);
		return craft;
	}

	@Test
	void suppressedSquadAsks() {
		fight();
		suppress(asker);
		step();
		assertEquals(asker.id, request().squadId());
		assertEquals(Target.SOLDIERS, request().target());
		assertEquals(ArmyScene.PLACE.x() + GAP, request().place().x(), 0.01);
	}

	@Test
	void squadThatCannotHurtATankAsks() {
		scene.craft(enemy, "civilizations:tank", 20);
		fight();
		step();
		assertEquals(Target.CRAFT, request().target());
	}

	@Test
	void squadThatReachesItsTargetDoesNotAsk() {
		fight();
		step();
		assertTrue(battle.requests.isEmpty());
	}

	@Test
	void squadHasOneRequestOnly() {
		fight();
		suppress(asker);
		step();
		step();
		assertEquals(1, battle.requests.size());
	}

	@Test
	void requestEndsAfterItsTime() {
		fight();
		suppress(asker);
		step();
		tick += HelpRequests.LASTS;
		step();
		assertTrue(battle.requests.isEmpty());
	}

	@Test
	void nearestFreeSquadAnswers() {
		gun(-30);
		Squad near = gun(-5);
		fight();
		suppress(asker);
		step();
		assertEquals(OptionalInt.of(near.id), request().answeredBy());
	}

	@Test
	void squadWithAnOrderOfAPlayerIsNotFree() {
		Squad gun = gun(-5);
		gun.order = Order.of(Order.HOLD, new OrderTarget.Place(ArmyScene.PLACE),
			new Order.Giver(ownKing.id, Optional.of(new PlayerRef(new UUID(1, 2))), Role.RULER), 0);
		fight();
		suppress(asker);
		step();
		assertTrue(request().isOpen());
	}

	@Test
	void gunAnswersWithFire() {
		Squad tank = scene.craft(enemy, "civilizations:tank", 0);
		place(tank, GAP);
		Squad gun = gun(-5);
		fight();
		battle.gap = GAP;
		own.squads.forEach(squad -> squad.order = Order.hold(ArmyScene.PLACE));
		enemy.squads.forEach(squad -> squad.order = Order.hold(ArmyScene.PLACE));
		Squad target = enemy.squads.getFirst();
		target.members.forEach(soldier -> soldier.ammunition = 0);
		asker.members.forEach(soldier -> soldier.ammunition = 0);
		battle.requests.add(new HelpRequest(99, asker.id, BattlefieldPlace.of(target), Target.SOLDIERS, 0,
			OptionalInt.of(gun.id)));
		double tankHealth = craft(tank).partHealth.values().stream().mapToDouble(d -> d).sum();
		for (int step = 1; step <= 25; step++) {
			FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(), BattleScene.RULES.calibration(), step);
		}
		assertTrue(craft(gun).heavyAmmunition < 20);
		assertTrue(target.members.size() < 10
			|| target.members.stream().anyMatch(soldier -> soldier.healthPart < 1));
		assertEquals(tankHealth, craft(tank).partHealth.values().stream().mapToDouble(d -> d).sum());
	}

	@Test
	void aircraftOnSupportAnswers() {
		Craft bomber = aircraft("civilizations:bomber");
		BattleScene.soldiers(enemy).forEach(soldier -> soldier.ammunition = 0);
		fight();
		suppress(asker);
		step();
		assertEquals(OptionalInt.of(bomber.id), request().answeredBy());
		for (int step = 1; step <= 20; step++) {
			FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(), BattleScene.RULES.calibration(), step);
		}
		assertTrue(bomber.heavyAmmunition < 40);
	}

	@Test
	void farAircraftDoesNotAnswer() {
		Craft bomber = aircraft("civilizations:bomber");
		bomber.motion = CraftMotion.at(ArmyScene.PLACE.add(new Vec3d(Missions.ALARM + GAP + 1, 90, 0)), 0);
		fight();
		suppress(asker);
		step();
		assertTrue(request().isOpen());
	}

	@Test
	void aircraftWithoutARequestDoesNotJoin() {
		Craft bomber = aircraft("civilizations:bomber");
		fight();
		for (int step = 1; step <= 20; step++) {
			FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(), BattleScene.RULES.calibration(), step);
		}
		assertEquals(40, bomber.heavyAmmunition);
	}

	@Test
	void aircraftAloneDoesNotHoldABattle() {
		Craft bomber = aircraft("civilizations:bomber");
		fight();
		battle.requests.add(new HelpRequest(99, asker.id, ArmyScene.PLACE, Target.SOLDIERS, 0,
			OptionalInt.of(bomber.id)));
		asker.morale = 0;
		BattleReport report = FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(),
			BattleScene.RULES.calibration(), 1);
		assertEquals(1, report.winnerSide());
	}

	private Squad fleet(Kingdom kingdom, double east) {
		Army fleet = scene.army(kingdom, RIFLEMAN, 0);
		Squad ship = scene.craft(fleet, "civilizations:cruiser", 40);
		craft(ship).motion = CraftMotion.at(ArmyScene.PLACE.add(new Vec3d(east, 0, 0)), 0);
		return ship;
	}

	@Test
	void shipNearTheCoastBombards() {
		fight();
		Squad ship = fleet(ownKing, -60);
		suppress(asker);
		step();
		assertEquals(OptionalInt.of(ship.id), request().answeredBy());
		for (int step = 1; step <= 20; step++) {
			FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(), BattleScene.RULES.calibration(), step);
		}
		assertTrue(craft(ship).heavyAmmunition < 40);
	}

	@Test
	void shipFarFromTheCoastDoesNotAnswer() {
		fight();
		fleet(ownKing, -200);
		suppress(asker);
		step();
		assertTrue(request().isOpen());
	}

	@Test
	void engineerOpensAWall() {
		assertHelperOpensAWall("civilizations:engineer");
	}

	@Test
	void grenadierOpensAWall() {
		assertHelperOpensAWall("civilizations:grenadier");
	}

	private void assertHelperOpensAWall(String unit) {
		Village town = scene.scene.capital(enemyKing);
		Gate gate = Gates.place(scene.state, town.id, new Pos(20, 64, 10), true, 3, 3).orElseThrow();
		scene.add(own, unit, 5);
		Squad helper = own.squads.getLast();
		fight();
		asker.report = SquadReport.cannot(SquadMind.NO_WAY);
		step();
		assertEquals(Target.OBSTACLE, request().target());
		assertEquals(OptionalInt.of(helper.id), request().answeredBy());
		assertEquals(Order.ATTACK, helper.order.type());
		tick = 200;
		step();
		assertTrue(Gates.of(scene.state, town.id).stream()
			.anyMatch(found -> found.id() == gate.id() && found.lost() > 0));
	}

	@Test
	void lostHelperOpensTheRequestAgain() {
		Squad far = gun(-30);
		Squad near = gun(-5);
		fight();
		suppress(asker);
		step();
		assertEquals(OptionalInt.of(near.id), request().answeredBy());
		near.members.clear();
		step();
		assertEquals(OptionalInt.of(far.id), request().answeredBy());
	}

	@Test
	void oneHelperForOneRequest() {
		scene.add(own, RIFLEMAN, 5);
		Squad gun = gun(-5);
		fight();
		suppress(asker);
		suppress(own.squads.get(1));
		step();
		assertEquals(2, battle.requests.size());
		assertEquals(1, battle.requests.stream()
			.filter(request -> request.answeredBy().equals(OptionalInt.of(gun.id))).count());
		assertEquals(1, battle.requests.stream().filter(HelpRequest::isOpen).count());
	}

	@Test
	void fireStopsWhenFriendsAreNear() {
		gun(-20);
		fight();
		suppress(asker);
		step();
		assertFalse(request().isOpen());
		battle.near = true;
		place(asker, GAP - 5);
		step();
		assertTrue(battle.requests.isEmpty());
	}

	@Test
	void alliesShareRequests() {
		Kingdom allyKing = scene.scene.kingdom("Ally", 40);
		Army ally = scene.army(allyKing, RIFLEMAN, 5);
		Squad gun = scene.craft(ally, CANNON, 20);
		fight();
		battle.sides.set(0, new BattleSide(List.of(own.id, ally.id), List.of()));
		suppress(asker);
		step();
		assertEquals(OptionalInt.of(gun.id), request().answeredBy());
	}

	@Test
	void enemyDoesNotAnswer() {
		scene.craft(enemy, CANNON, 20);
		fight();
		suppress(asker);
		HelpRequests.step(scene.state, BattleScene.RULES.catalog(), battle, tick);
		assertTrue(request().isOpen());
	}

	@Test
	void pinnedSquadAsksForTheGreaterDanger() {
		Squad tank = scene.craft(enemy, "civilizations:tank", 20);
		fight();
		place(tank, 2 * GAP);
		step();
		assertEquals(Target.CRAFT, request().target());
		suppress(asker);
		step();
		assertEquals(Target.SOLDIERS, request().target());
	}

	@Test
	void oneCraftGetsOneRequest() {
		scene.add(own, RIFLEMAN, 24);
		scene.craft(enemy, "civilizations:tank", 20);
		fight();
		step();
		assertEquals(1, battle.requests.size());
	}

	@Test
	void helperWithoutTheDamageDoesNotAnswer() {
		scene.add(own, "civilizations:assault_infantry", 10);
		scene.craft(enemy, "civilizations:tank", 20);
		fight();
		step();
		assertTrue(request().isOpen());
	}

	@Test
	void helperAimsAtTheKindOfTheRequest() {
		Squad tank = scene.craft(enemy, "civilizations:tank", 20);
		fight();
		place(tank, 2 * GAP);
		HelpRequests.Targets targets = HelpRequests.Targets.of(BattleScene.RULES.catalog(), enemy.squads);
		HelpRequest againstATank = new HelpRequest(1, asker.id, ArmyScene.PLACE, Target.CRAFT, 0, OptionalInt.empty());
		HelpRequest againstSoldiers = new HelpRequest(2, asker.id, ArmyScene.PLACE, Target.SOLDIERS, 0, OptionalInt.empty());
		assertEquals(Optional.of(tank), targets.nearest(againstATank));
		assertEquals(Optional.of(enemy.squads.getFirst()), targets.nearest(againstSoldiers));
	}

	private static final class BattlefieldPlace {
		static Vec3d of(Squad squad) {
			Soldier first = squad.members.getFirst();
			return first.position;
		}
	}
}
