package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class HullCollisionTest {
	private static final CraftShape SHIP = SampleCraft.SHIP.shape();
	private static final CraftShape TANK = SampleCraft.TANK.shape();
	private static final CraftShape HEAVY = new CraftShape("heavy", CraftKind.TRACK, 6, 3.6, 2.6, 1, 0.5, 3, 0,
		CraftShape.Take.PROPELLER, CraftShape.inTheMiddle(1), CraftShape.Handling.PROPELLER, Weight.HEAVY);
	private static final double HALF = 0.3;
	private static final double TALL = 1.8;

	private static CraftMotion at(double x, double z, double yaw) {
		return CraftMotion.at(new Vec3d(x, 0, z), yaw);
	}

	@Test
	void boxesCoverTheHullOnly() {
		var boxes = HullBoxes.near(SHIP, at(0, 0, 0), Vec3d.ZERO, 100);
		assertEquals(3.5, boxes.stream().mapToDouble(box -> box.high().x()).max().orElseThrow(), 1.0E-6);
		assertEquals(14, boxes.stream().mapToDouble(box -> box.high().z()).max().orElseThrow(), 1.0E-6);
		assertTrue(boxes.stream().allMatch(box -> box.high().y() == SHIP.seatHeight()), "one flat deck");
	}

	@Test
	void onlyNearBoxesAreMade() {
		assertTrue(HullBoxes.near(SHIP, at(0, 0, 30), Vec3d.ZERO, 1).size() < 40, "too many boxes");
		assertTrue(HullBoxes.near(SHIP, at(0, 0, 30), new Vec3d(50, 0, 50), 1).isEmpty(), "far away");
	}

	@Test
	void personMovesAndTurnsWithTheDeck() {
		Vec3d feet = new Vec3d(0, SHIP.seatHeight(), 10);
		assertTrue(HullBoxes.standsOn(SHIP, at(0, 0, 0), feet, HALF));
		Vec3d carried = HullBoxes.carried(SHIP, at(0, 0, 0), at(5, 0, 90), feet);
		assertEquals(-5, carried.x(), 1.0E-6);
		assertEquals(0, carried.z(), 1.0E-6);
		assertEquals(feet.y(), carried.y(), 1.0E-6);
	}

	@Test
	void personInsideGoesToTheNearestSide() {
		Vec3d free = HullBoxes.pushedOut(TANK, at(0, 0, 0), new Vec3d(1.5, 0, 0), HALF, TALL).orElseThrow();
		assertEquals(TANK.width() / 2 + HALF, free.x(), 1.0E-6);
		assertEquals(0, free.z(), 1.0E-6);
		assertTrue(HullBoxes.pushedOut(TANK, at(0, 0, 0), new Vec3d(3, 0, 0), HALF, TALL).isEmpty(), "beside it");
	}

	@Test
	void personJustBelowTheDeckGoesUp() {
		Vec3d feet = new Vec3d(0, SHIP.seatHeight() - 0.3, 0);
		assertEquals(SHIP.seatHeight(), HullBoxes.pushedOut(SHIP, at(0, 0, 0), feet, HALF, TALL).orElseThrow().y(), 1.0E-6);
	}

	@Test
	void smallAndTetheredCraftsAreNotSolid() {
		assertTrue(HullBoxes.isSolid(TANK));
		assertFalse(HullBoxes.isSolid(new CraftShape("drone", CraftKind.HOVER, 2, 2, 0.8, 0.5, 0.7, 3, 0,
			CraftShape.Take.PROPELLER, CraftShape.inTheMiddle(0.5), CraftShape.Handling.PROPELLER, Weight.LIGHT)));
	}

	@Test
	void overlappingVehiclesGoApart() {
		Vec3d push = HullPush.apart(TANK, at(3, 0, 0), TANK, at(0, 0, 0));
		assertEquals(0.2, push.x(), 1.0E-6);
		assertEquals(0, push.z(), 1.0E-6);
		assertEquals(Vec3d.ZERO, HullPush.apart(TANK, at(4, 0, 0), TANK, at(0, 0, 0)));
	}

	@Test
	void lighterVehicleMovesMore() {
		double light = HullPush.shareOf(TANK, HEAVY);
		double heavy = HullPush.shareOf(HEAVY, TANK);
		assertTrue(light > heavy, light + " " + heavy);
		assertEquals(1, light + heavy, 1.0E-6);
		assertEquals(1, HullPush.shareOf(HEAVY, SHIP), 1.0E-6);
	}

	@Test
	void pushNeverIsFasterThanTheVehicle() {
		CraftMotion before = at(0, 0, 0);
		CraftMotion now = new CraftMotion(new Vec3d(0, 0, 0.4), 0, 0, 0, 0.4);
		CraftMotion pushed = HullPush.pushed(before, now, new Vec3d(2, 0, 0), 0.4);
		assertTrue(pushed.position().horizontalLength() <= 0.4 + 1.0E-6);
		assertEquals(0.4, pushed.speed(), 1.0E-6);
		assertTrue(HullPush.pushed(before, now, new Vec3d(0, 0, -1), 0.4).speed() < 0.4, "a hit in front slows it");
	}
}
