package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult.Outcome;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class BulletsOnCraftTest {
	private static final UnitType TANK =
		TestCatalogs.withTestPack(error -> { }).unit("testpack:test_tank").orElseThrow();

	private final Craft tank = new Craft(91, "Tank", TANK.id(), 1, new CraftMotion(ArmyScene.PLACE, 30, 0, 0, 0));

	private double lost(String side, double damage) {
		return CraftParts.bullet(tank, TANK, side, damage).healthLost();
	}

	@Test
	void aWeakBulletStillDoesDamage() {
		double lost = lost(CraftParts.FRONT, 3);
		assertTrue(lost > 0 && lost < 1, "lost " + lost);
		assertEquals(1 - lost / 100, CraftParts.health(tank, CraftParts.BODY), 1e-9);
	}

	@Test
	void eachBulletOfABurstCounts() {
		double first = lost(CraftParts.FRONT, 3);
		assertEquals(first, lost(CraftParts.FRONT, 3), 1e-9);
		assertEquals(1 - 2 * first / 100, CraftParts.health(tank, CraftParts.BODY), 1e-9);
	}

	@Test
	void aStrongBulletNeverDoesLessThanAWeakOne() {
		double before = 0;
		for (double damage = 0.5; damage < 40; damage += 0.5) {
			tank.partHealth.clear();
			double lost = lost(CraftParts.FRONT, damage);
			assertTrue(lost > before, damage + " does " + lost);
			before = lost;
		}
	}

	@Test
	void theRearIsWeaker() {
		double front = lost(CraftParts.FRONT, 5);
		assertTrue(lost(CraftParts.REAR, 5) > front * 1.5);
	}

	@Test
	void bulletsDestroyACraftInTheEnd() {
		PartResult result = PartResult.NOTHING;
		for (int shot = 0; shot < 1000 && result.outcome() != Outcome.DESTROYED; shot++) {
			result = CraftParts.bullet(tank, TANK, CraftParts.FRONT, 8);
		}
		assertEquals(Outcome.DESTROYED, result.outcome());
		assertEquals(PartResult.NOTHING, CraftParts.bullet(tank, TANK, CraftParts.FRONT, 8));
	}

	@Test
	void aBulletFromBehindHitsTheRear() {
		Vec3d ahead = new DeckSpot(1, 0).world(Vec3d.ZERO, 30, 0);
		assertEquals(CraftParts.REAR, CraftParts.sideHit(30, ahead.scale(6)));
		assertEquals(CraftParts.FRONT, CraftParts.sideHit(30, ahead.scale(-6)));
		assertEquals(CraftParts.FRONT, CraftParts.sideHit(30, new Vec3d(-ahead.z(), 0, ahead.x())));
		assertEquals(CraftParts.FRONT, CraftParts.sideHit(30, new Vec3d(0, -6, 0)));
	}
}
