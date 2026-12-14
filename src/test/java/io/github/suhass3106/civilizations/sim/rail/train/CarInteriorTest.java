package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CarInteriorTest {
	private static final List<CarKind> LC = List.of(CarKind.LOCOMOTIVE, CarKind.COACH);
	private static final List<CarKind> LCC = List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.COACH);
	private static final List<CarKind> LCW = List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.WAGON);
	private static final double STEP = CarInterior.WALK_SPEED;

	private static RiderSpot walker(int car, double x, double z) {
		return new RiderSpot(1, car, x, z, RiderMode.WALKING, RiderSpot.NO_SEAT);
	}

	@Test
	void aisleClampsTheSide() {
		RiderSpot spot = CarInterior.move(LC, walker(1, 0, 0), 0, 2);
		assertEquals(0.6, spot.localZ(), 1e-9);
	}

	@Test
	void lastCoachEndStops() {
		RiderSpot spot = CarInterior.move(LC, walker(1, -3.4, 0), -STEP, 0);
		assertEquals(1, spot.carIndex());
		assertEquals(-3.5, spot.localX(), 1e-9);
	}

	@Test
	void noGangwayIntoTheLocomotive() {
		RiderSpot spot = CarInterior.move(LC, walker(1, 3.4, 0), STEP, 0);
		assertEquals(1, spot.carIndex());
		assertEquals(3.5, spot.localX(), 1e-9);
	}

	@Test
	void gangwayMovesToTheNextCoach() {
		RiderSpot spot = CarInterior.move(LCC, walker(2, 3.4, 0.2), STEP, 0);
		assertEquals(1, spot.carIndex());
		assertEquals(-3.5, spot.localX(), 1e-9);
		assertEquals(0.2, spot.localZ(), 1e-9);
	}

	@Test
	void noGangwayIntoAWagon() {
		RiderSpot spot = CarInterior.move(LCW, walker(1, -3.4, 0), -STEP, 0);
		assertEquals(1, spot.carIndex());
		assertEquals(-3.5, spot.localX(), 1e-9);
	}

	@Test
	void cabClampsToTheCabBox() {
		RiderSpot spot = CarInterior.move(LC, walker(0, CarInterior.cabCentre(), 0), 5, 5);
		assertEquals(-0.8, spot.localX(), 1e-9);
		assertEquals(0.55, spot.localZ(), 1e-9);
	}

	@Test
	void forwardKeyWalksAlongTheCar() {
		double[] step = CarInterior.walkStep(-90, -90, true, false, false, false);
		assertEquals(STEP, step[0], 1e-9);
		assertEquals(0, step[1], 1e-9);
	}

	@Test
	void rightKeyWalksToTheRightOfTheCar() {
		double[] step = CarInterior.walkStep(0, 0, false, false, false, true);
		assertEquals(0, step[0], 1e-9);
		assertEquals(STEP, step[1], 1e-9);
	}

	@Test
	void facingBackwardsWalksToTheRear() {
		double[] step = CarInterior.walkStep(90, -90, true, false, false, false);
		assertEquals(-STEP, step[0], 1e-9);
	}

	@Test
	void spotFollowsThePitch() {
		CarPose pose = CarPose.of(CarPoseTest.line(new io.github.suhass3106.civilizations.sim.rail.Vec3d(0, 64, 0),
			new io.github.suhass3106.civilizations.sim.rail.Vec3d(100, 74, 0)), 50, 2.8);
		double centre = CarInterior.world(pose, walker(1, 0, 0)).y();
		double end = CarInterior.world(pose, walker(1, 3.5, 0)).y();
		assertEquals(3.5 * Math.sin(Math.atan(0.1)), end - centre, 1e-6);
		double seated = CarInterior.world(pose, walker(1, 0, 0).as(RiderMode.SEATED, 0)).y();
		assertTrue(seated < centre);
	}

	@Test
	void seatedRiderDoesNotMove() {
		RiderSpot seated = walker(1, 0, 0).as(RiderMode.SEATED, 0);
		assertEquals(seated, CarInterior.move(LC, seated, 1, 1));
	}

	@Test
	void seatsAreEightAlongTheSides() {
		List<double[]> seats = CarInterior.seats(CarKind.COACH, 8);
		assertEquals(8, seats.size());
		assertEquals(-1.5, seats.get(0)[0], 1e-9);
		assertEquals(1.5, seats.get(3)[0], 1e-9);
		assertEquals(-0.6, seats.get(0)[1], 1e-9);
		assertEquals(0.6, seats.get(4)[1], 1e-9);
		assertTrue(CarInterior.seats(CarKind.WAGON, 8).isEmpty());
	}

	@Test
	void takenSeatIsSkipped() {
		RiderSpot spot = walker(1, -1.5, -0.3);
		assertEquals(OptionalInt.of(0), CarInterior.nearestFreeSeat(spot, CarKind.COACH, 8, Set.of()));
		OptionalInt next = CarInterior.nearestFreeSeat(spot, CarKind.COACH, 8, Set.of(0));
		assertTrue(next.isPresent());
		assertTrue(next.getAsInt() != 0);
	}

	@Test
	void noSeatFurtherThanOneAndAHalf() {
		assertEquals(OptionalInt.empty(), CarInterior.nearestFreeSeat(walker(1, 3.5, 0), CarKind.COACH, 8, Set.of()));
	}
}
