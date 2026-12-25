package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields.Result;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import org.junit.jupiter.api.Test;

class MinefieldsTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String MINE = "civilizations:land_mine";
	private static final String AMMUNITION = "civilizations:heavy_ammunition";
	private static final Vec3d MIDDLE = new Vec3d(0, 64, 0);
	private static final Vec3d EDGE = new Vec3d(-10, 64, 0);
	private static final double ALWAYS = 0;

	private final ArmyScene scene = new ArmyScene();
	private final Kingdom own = scene.kingdom("Own", 6);
	private final Kingdom enemy = scene.kingdom("Enemy", 6);
	private final Kingdom neutral = scene.kingdom("Neutral", 6);
	private final War war = Wars.declare(scene.state, own, enemy, "test", 0);

	private void field(int mines) {
		scene.state.military.records.minefields.add(new Minefield(900, own.id, MINE, MIDDLE, 12, mines));
	}

	private List<Minefield> fields() {
		return scene.state.military.records.minefields;
	}

	private Craft craft(String type, Kingdom owner) {
		String id = "civilizations:" + type;
		Craft craft = new Craft(scene.state.military.newId(), id, id, owner.id, CraftMotion.at(MIDDLE, 0));
		scene.state.military.crafts.add(craft);
		return craft;
	}

	private boolean drive(Craft craft) {
		return Minefields.drive(scene.state, CATALOG, craft, EDGE, MIDDLE, ALWAYS, () -> true);
	}

	private boolean walk(Kingdom kingdom) {
		Squad squad = scene.squad(kingdom, 2);
		Army army = scene.state.military.armies.getLast();
		Soldier soldier = squad.members.getFirst();
		soldier.position = MIDDLE;
		return Minefields.walk(scene.state, army, squad, soldier, EDGE, ALWAYS);
	}

	@Test
	void mineStopsATank() {
		field(10);
		Craft tank = craft("tank", enemy);
		assertTrue(drive(tank));
		assertFalse(CraftParts.canMove(tank));
		assertEquals(9, fields().getFirst().mines());
	}

	@Test
	void aircraftDoesNotTouchAMine() {
		field(10);
		assertFalse(drive(craft("fighter", enemy)));
	}

	@Test
	void soldierDiesOnAMine() {
		field(10);
		assertTrue(walk(enemy));
		assertEquals(1, scene.state.military.armies.getLast().squads.getFirst().members.size());
	}

	@Test
	void ownSoldiersKnowTheMinefield() {
		field(10);
		assertFalse(walk(own));
	}

	@Test
	void neutralPersonIsNotHurt() {
		field(10);
		assertFalse(walk(neutral));
	}

	@Test
	void lastMineRemovesTheField() {
		field(1);
		assertTrue(drive(craft("tank", enemy)));
		assertTrue(fields().isEmpty());
	}

	@Test
	void standingStillIsSafeAndALongerWayIsMoreDangerous() {
		Minefield field = new Minefield(1, own.id, MINE, MIDDLE, 12, 10);
		assertEquals(0, field.chance(3, 0));
		assertTrue(field.chance(3, 10) > field.chance(3, 5));
		assertTrue(field.chance(3, 5) > field.chance(0.6, 5));
	}

	@Test
	void peaceRemovesTheMines() {
		field(10);
		Wars.end(scene.state, war.id);
		assertTrue(fields().isEmpty());
	}

	@Test
	void minesStayWhileAnotherWarGoesOn() {
		field(10);
		Wars.declare(scene.state, own, neutral, "test", 0);
		Wars.end(scene.state, war.id);
		assertEquals(1, fields().size());
	}

	@Test
	void minesCostAmmunitionOfTheNearestTown() {
		Vec3d place = new Vec3d(scene.capital(own).centre.x() + 50, 64, 0);
		TopicTree open = TopicTree.EMPTY;
		assertEquals(Result.NO_GOODS, Minefields.lay(scene.state, CATALOG, open, own, MINE, place, 10));
		scene.capital(own).stockpile.setCapacity(100);
		scene.capital(own).stockpile.add(AMMUNITION, 15);
		assertEquals(Result.LAID, Minefields.lay(scene.state, CATALOG, open, own, MINE, place, 10));
		assertEquals(5, scene.capital(own).stockpile.count(AMMUNITION));
		assertEquals(Result.TOO_FAR,
			Minefields.lay(scene.state, CATALOG, open, own, MINE, new Vec3d(0, 64, 9000), 1));
	}

	@Test
	void copyKeepsTheMinefields() {
		field(10);
		var copy = scene.state.military.records.copy();
		assertEquals(scene.state.military.records, copy);
		copy.minefields.clear();
		assertNotEquals(scene.state.military.records, copy);
	}
}
