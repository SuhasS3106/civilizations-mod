package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.tactic.BattlefieldView;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArtilleryTest {
	private static final String CANNON = "civilizations:cannon";
	private static final Path CHARGE = Path.of("src/main/resources/data/civilizations/civ_strategy/all_out_charge.json");
	private static final MilitaryCatalog CATALOG = BattleScene.RULES.catalog();
	private static final int POST = 700;
	private static final double WALL_HEALTH = 8 * 3 * 20;

	private final BattleScene scene = new BattleScene();
	private final Army own = scene.army("Arden", BattleScene.SWORDSMAN, 12);
	private final Army enemy = scene.army("Brenn", BattleScene.SWORDSMAN, 12);
	private final Squad guns = scene.craft(own, CANNON, 40);

	private static void put(Squad squad, double x) {
		squad.members.forEach(soldier -> soldier.position = new Vec3d(x, 64, 0));
	}

	private Vec3d placeOfTheGuns(double front, double enemyAt) {
		put(own.squads.getFirst(), front);
		put(guns, front);
		enemy.squads.forEach(squad -> put(squad, enemyAt));
		Battle battle = scene.battle(own, enemy, 0);
		battle.near = true;
		Strategy charge = ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, TestCatalogs.json(CHARGE)).getOrThrow();
		scene.state.military.research.computeIfAbsent(own.kingdomId,
			id -> new ResearchState()).finished.add(charge.topic());
		Strategies.select(scene.state, CATALOG, charge, own);
		Order order = Strategies.step(charge, own, BattlefieldView.of(scene.state, own, CATALOG), 10).stream()
			.filter(given -> given.squadId() == guns.id).findFirst().orElseThrow().order();
		assertEquals(Order.HOLD, order.type());
		return ((OrderTarget.Place) order.target()).position();
	}

	private Craft cannon() {
		return scene.state.military.crafts.getFirst();
	}

	@Test
	void artilleryStaysBehindTheFront() {
		assertEquals(-12, placeOfTheGuns(0, 60).x(), 1e-6);
		assertTrue(guns.strict);
	}

	@Test
	void artilleryKeepsItsDistanceWhenTheFrontIsNear() {
		assertEquals(20 - 48, placeOfTheGuns(0, 20).x(), 1e-6);
	}

	@Test
	void artilleryDoesNotMoveWithoutProtection() {
		own.squads.getFirst().members.forEach(soldier -> Losses.die(scene.state, soldier));
		own.squads.removeFirst();
		assertEquals(5, placeOfTheGuns(5, 60).x(), 1e-6);
	}

	@Test
	void cannonBreaksAMedievalWallIn12Shots() {
		double damage = Bombardment.damage(CATALOG.weapon(CANNON).orElseThrow().blast().orElseThrow());
		assertEquals(12, Math.ceil(WALL_HEALTH / damage));
	}

	@Test
	void loadedCannonWaitsForANewCrew() {
		CraftLife.step(scene.state, CATALOG, 20);
		guns.members.forEach(soldier -> Losses.die(scene.state, soldier));
		guns.members.clear();
		CraftLife.step(scene.state, CATALOG, 20);
		assertTrue(cannon().crew.isEmpty());
		assertEquals(40, cannon().heavyAmmunition);
		scene.add(own, CANNON, 2);
		own.squads.getLast().crafts.add(cannon().id);
		own.squads.getLast().members.forEach(soldier -> soldier.position = cannon().motion.position());
		CraftLife.step(scene.state, CATALOG, 20);
		assertFalse(cannon().crew.isEmpty());
		assertEquals(40, cannon().heavyAmmunition);
	}

	@Test
	void horsesPullACannonOnAMarch() {
		var type = CATALOG.unit(CANNON).orElseThrow();
		assertTrue(type.movement().mount().isPresent());
		assertTrue(type.movement().speed() > type.movement().mount().orElseThrow().footSpeed());
	}

	private Village post() {
		scene.state.military.crafts.clear();
		Kingdom owner = scene.state.kingdoms.stream().filter(k -> k.id == own.kingdomId).findFirst().orElseThrow();
		Village town = scene.scene.capital(owner);
		town.buildings.add(new Building(POST, "civilizations:cannon_post", 1, town.centre, 0,
			Set.of(new Pos(town.centre.x(), town.centre.y(), town.centre.z())), 0, 0));
		town.buildingEffects.put(POST, Effects.NONE.with(Works.post(CANNON)));
		town.stockpile.setCapacity(5000);
		town.stockpile.add(Goods.WOOD, 40);
		town.stockpile.add(Goods.METAL, 40);
		town.stockpile.add(Goods.HEAVY_AMMUNITION, 100);
		Citizen worker = town.citizens.stream().filter(Citizen::civilianAdult).findFirst().orElseThrow();
		worker.job = Job.STAFF;
		worker.workplaceId = POST;
		return town;
	}

	@Test
	void postOwnsOneCannonWithShellsOfTheTown() {
		Village town = post();
		Posts.daily(scene.state, CATALOG);
		Posts.daily(scene.state, CATALOG);
		assertEquals(1, scene.state.military.crafts.size());
		assertEquals(POST, cannon().postId);
		assertEquals(40, cannon().heavyAmmunition);
		assertEquals(60, town.stockpile.count(Goods.HEAVY_AMMUNITION));
		assertEquals(0, town.stockpile.count(Goods.METAL));
	}

	@Test
	void postWithoutItsBuildingLosesTheCannon() {
		Village town = post();
		Posts.daily(scene.state, CATALOG);
		town.buildingEffects.remove(POST);
		Posts.daily(scene.state, CATALOG);
		assertTrue(scene.state.military.crafts.isEmpty());
	}

	@Test
	void farPostShootsAtABesiegingArmy() {
		Village town = post();
		BattleScene.soldiers(enemy).forEach(soldier -> soldier.position =
			new Vec3d(town.centre.x() + 50, town.centre.y(), town.centre.z()));
		Kingdom defender = scene.state.kingdoms.stream().filter(k -> k.id == own.kingdomId).findFirst().orElseThrow();
		Kingdom attacker = scene.state.kingdoms.stream().filter(k -> k.id == enemy.kingdomId).findFirst().orElseThrow();
		Wars.declare(scene.state, attacker, defender, "test", 0);
		Posts.daily(scene.state, CATALOG);
		assertEquals(20, cannon().heavyAmmunition);
		List<Soldier> soldiers = BattleScene.soldiers(enemy);
		assertTrue(soldiers.stream().anyMatch(soldier -> soldier.healthPart < 1));
	}

	@Test
	void farPostWithoutStaffDoesNotShoot() {
		Village town = post();
		town.citizens.forEach(citizen -> citizen.workplaceId = null);
		Kingdom defender = scene.state.kingdoms.stream().filter(k -> k.id == own.kingdomId).findFirst().orElseThrow();
		Kingdom attacker = scene.state.kingdoms.stream().filter(k -> k.id == enemy.kingdomId).findFirst().orElseThrow();
		Wars.declare(scene.state, attacker, defender, "test", 0);
		Posts.daily(scene.state, CATALOG);
		assertEquals(40, cannon().heavyAmmunition);
		assertEquals(ArmyScene.PLACE, BattleScene.soldiers(enemy).getFirst().position);
	}
}
