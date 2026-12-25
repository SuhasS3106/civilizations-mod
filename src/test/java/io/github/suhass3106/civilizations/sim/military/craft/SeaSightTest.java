package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SeaSightTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private final ArmyScene scene = new ArmyScene();
	private final Kingdom own = scene.kingdom("Own", 3);
	private final Kingdom enemy = scene.kingdom("Enemy", 3);
	private final Craft submarine = ship("submarine", own, 0);

	SeaSightTest() {
		Wars.declare(scene.state, own, enemy, "test", 0);
	}

	private Craft ship(String type, Kingdom owner, double x) {
		String id = "civilizations:" + type;
		Craft ship = new Craft(scene.state.military.newId(), id, id, owner.id, CraftMotion.at(new Vec3d(x, 62, 0), 0));
		ship.crew.put(Crew.DRIVER, new SoldierId(owner.capitalId, 1));
		ship.heavyAmmunition = 40;
		scene.state.military.crafts.add(ship);
		return ship;
	}

	@Test
	void enemyShipDoesNotFindASubmarine() {
		Craft cruiser = ship("cruiser", enemy, 40);
		assertEquals(Optional.empty(), SeaBattles.enemyOf(scene.state, CATALOG, cruiser));
		assertEquals(Optional.of(cruiser), SeaBattles.enemyOf(scene.state, CATALOG, submarine));
	}

	@Test
	void submarineIsSeenAfterItsAttack() {
		Craft cruiser = ship("cruiser", enemy, 40);
		SeaSight.showAfterAShot(scene.state, submarine);
		assertEquals(Optional.of(submarine), SeaBattles.enemyOf(scene.state, CATALOG, cruiser));
		scene.state.lastTick += 1200;
		assertEquals(Optional.empty(), SeaBattles.enemyOf(scene.state, CATALOG, cruiser));
	}

	@Test
	void destroyerFindsASubmarineForItsFleet() {
		Craft cruiser = ship("cruiser", enemy, 100);
		assertEquals(Optional.empty(), SeaBattles.enemyOf(scene.state, CATALOG, cruiser));
		ship("destroyer", enemy, 60);
		assertEquals(Optional.of(submarine), SeaBattles.enemyOf(scene.state, CATALOG, cruiser));
	}

	@Test
	void ownKingdomSeesItsSubmarine() {
		assertTrue(SeaSight.sees(scene.state, CATALOG, own.id, submarine));
	}
}
