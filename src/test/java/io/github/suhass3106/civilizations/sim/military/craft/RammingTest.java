package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.Ramming.Mover;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RammingTest {
	private static final CraftShape TANK = shape(CraftKind.TRACK, 6, 3.6, 2.6, Weight.HEAVY, null);
	private static final CraftShape TRUCK = shape(CraftKind.TRACK, 5, 2.5, 2.8, Weight.MEDIUM, null);
	private static final CraftShape JET = shape(CraftKind.WING, 10, 9, 3, Weight.LIGHT, null);
	private static final CraftShape CARRIER = shape(CraftKind.HULL, 104, 32, 14, Weight.LIGHT,
		new FlightDeck(4, 30, 20, 20, List.of()));

	private static CraftShape shape(CraftKind kind, int length, double width, double height, Weight weight,
			FlightDeck deck) {
		return new CraftShape("test", kind, length, width, height, 4, 0.5, 3, 0, CraftShape.Take.PROPELLER,
			CraftShape.inTheMiddle(1), CraftShape.Handling.PROPELLER, weight, Optional.ofNullable(deck));
	}

	private static Mover mover(CraftShape shape, Vec3d place, Vec3d velocity) {
		return new Mover(shape, CraftMotion.at(place, 0), velocity);
	}

	private static Mover parked(CraftShape shape) {
		return mover(shape, Vec3d.ZERO, Vec3d.ZERO);
	}

	@Test
	void vehiclesThatArePushedApartStillTouch() {
		assertTrue(Ramming.touches(mover(TANK, new Vec3d(0, 0, -5.5), Vec3d.ZERO), parked(TRUCK)));
		assertFalse(Ramming.touches(mover(TANK, new Vec3d(0, 0, -5.7), Vec3d.ZERO), parked(TRUCK)));
	}

	@Test
	void aHitFromTheFrontHasTheFullSpeed() {
		Mover tank = mover(TANK, new Vec3d(1, 0, -5.3), new Vec3d(0, 0, 0.5));
		assertEquals(0.5, Ramming.hitSpeed(tank, parked(TRUCK)), 1e-9);
		assertEquals(0.5, Ramming.hitSpeed(parked(TRUCK), tank), 1e-9);
		assertEquals(0.9, Ramming.hitSpeed(tank, mover(TRUCK, Vec3d.ZERO, new Vec3d(0, 0, -0.4))), 1e-9);
	}

	@Test
	void aFastJetThatIsDeepInTheTargetStillHitsWithItsSpeed() {
		Mover jet = mover(JET, new Vec3d(2.5, 0, -5.5), new Vec3d(0, 0, 2));
		assertEquals(2, Ramming.hitSpeed(jet, parked(TRUCK)), 1e-9);
	}

	@Test
	void vehiclesInAColumnOrSideBySideDoNotHit() {
		Vec3d way = new Vec3d(0, 0, 0.5);
		assertEquals(0, Ramming.hitSpeed(mover(TANK, new Vec3d(0, 0, -5.5), way), mover(TRUCK, Vec3d.ZERO, way)), 1e-9);
		double side = Ramming.hitSpeed(mover(TANK, new Vec3d(3.1, 0, -1), new Vec3d(-0.05, 0, 0.5)), parked(TRUCK));
		assertEquals(0.05, side, 1e-9);
	}

	@Test
	void aLandingOnTheRoofIsAHitFromAbove() {
		Mover jet = mover(JET, new Vec3d(0, 2.7, 0), new Vec3d(0, -0.4, 0));
		assertTrue(Ramming.touches(jet, parked(TRUCK)));
		assertEquals(0.4, Ramming.hitSpeed(jet, parked(TRUCK)), 1e-9);
	}

	@Test
	void anAircraftOnTheDeckDoesNotTouchTheShip() {
		assertFalse(Ramming.touches(mover(JET, new Vec3d(0, 3.9, 0), Vec3d.ZERO), parked(CARRIER)));
		assertTrue(Ramming.touches(mover(JET, new Vec3d(0, 1, 0), Vec3d.ZERO), parked(CARRIER)));
	}

	@Test
	void aSoftBumpDoesNothing() {
		assertEquals(0, Ramming.lostShare(TRUCK, TANK, 0.19), 1e-9);
	}

	@Test
	void theLightVehicleLosesMuchMore() {
		double truck = Ramming.lostShare(TRUCK, TANK, 0.5);
		double tank = Ramming.lostShare(TANK, TRUCK, 0.5);
		assertTrue(truck > 0.5 && truck < 1, "truck " + truck);
		assertTrue(tank > 0 && tank < 0.1, "tank " + tank);
		assertEquals(1, Ramming.lostShare(TRUCK, TANK, 1), 1e-9);
	}

	@Test
	void equalVehiclesLoseTheSame() {
		assertEquals(0.25, Ramming.lostShare(TRUCK, TRUCK, 0.6), 1e-9);
	}
}
