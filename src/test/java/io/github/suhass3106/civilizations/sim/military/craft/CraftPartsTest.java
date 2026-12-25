package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult.Outcome;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.Test;

class CraftPartsTest {
	private static final UnitType TANK =
		TestCatalogs.withTestPack(error -> { }).unit("testpack:test_tank").orElseThrow();

	private final Craft tank = new Craft(90, "Tank", TANK.id(), 1, new CraftMotion(ArmyScene.PLACE, 30, 0, 0, 0.4));

	private PartResult hit(String part, String side, double damage) {
		return CraftParts.hit(tank, TANK, part, side, damage);
	}

	@Test
	void weakHitDoesNothing() {
		assertEquals(PartResult.NOTHING, hit("body", "front", 8));
		assertTrue(tank.partHealth.isEmpty());
		assertEquals(PartResult.NOTHING, hit("no_such_part", "front", 80));
	}

	@Test
	void weakSideHasItsOwnThreshold() {
		assertEquals(Outcome.DAMAGED, hit("body", "rear", 8).outcome());
	}

	@Test
	void armourUsesTheMinecraftFormula() {
		assertEquals(20 * (1 - 2.0 / 25), hit("body", "front", 20).healthLost(), 1e-9);
		assertEquals(12, hit("engine", "front", 12).healthLost(), 1e-9);
	}

	@Test
	void eachPartHasItsOwnProtectionOf10Ticks() {
		hit("engine", "front", 10);
		assertEquals(Outcome.PROTECTED, hit("engine", "front", 10).outcome());
		assertEquals(2, hit("engine", "front", 12).healthLost(), 1e-9);
		assertEquals(Outcome.DAMAGED, hit("weapon", "front", 10).outcome());
		CraftParts.rest(tank, 10);
		assertEquals(10, hit("engine", "front", 10).healthLost(), 1e-9);
	}

	@Test
	void brokenEngineStopsTheCraft() {
		assertEquals(Outcome.BROKEN, hit("engine", "front", 60).outcome());
		assertEquals(0, tank.motion.speed());
		assertEquals(0, CraftParts.speedFactor(tank));
		assertEquals(ArmyScene.PLACE, tank.motion.position());
	}

	@Test
	void brokenBodyDestroysItAndSomeCrewSurvive() {
		ArmyScene scene = new ArmyScene();
		Squad squad = scene.squad(scene.kingdom("Arden", 20), 3);
		scene.state.military.crafts.add(tank);
		squad.crafts.add(tank.id);
		tank.crew.put("driver", squad.members.get(0).id);
		tank.crew.put("gunner", squad.members.get(1).id);
		assertEquals(Outcome.DESTROYED, hit("body", "front", 200).outcome());
		Iterator<Boolean> luck = List.of(true, false).iterator();
		List<SoldierId> dead = Wrecks.destroy(scene.state, TANK, tank, luck::next);
		assertEquals(List.of(squad.members.get(1).id), dead);
		assertEquals(SoldierState.READY, squad.members.get(0).state);
		assertEquals(SoldierState.DEAD, squad.members.get(1).state);
		assertTrue(scene.state.military.crafts.isEmpty());
		assertTrue(squad.crafts.isEmpty());
	}

	@Test
	void wreckGives30PercentOfItsMetal() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 5);
		Village home = scene.capital(arden);
		home.stockpile.setCapacity(500);
		tank.motion = CraftMotion.at(new Vec3d(home.centre.x(), 64, home.centre.z()), 0);
		Wrecks.destroy(scene.state, TANK, tank, () -> true);
		assertEquals(12, home.stockpile.count(Goods.METAL));
	}
}
