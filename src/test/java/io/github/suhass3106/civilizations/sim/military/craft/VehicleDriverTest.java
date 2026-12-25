package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class VehicleDriverTest {
	private static final double WIDTH = 3.2;
	private static final double LENGTH = 5;
	private static final int LONGEST_STOP = 100;
	private static final MovementProfile TANK = new MovementProfile("track", 0, 0.35, 0.02, 3, 1, 0);
	private static final VehiclePath.Profile SIZE = new VehiclePath.Profile(WIDTH, 1, 0);
	private static final Movement MOVEMENT = new TrackMovement();
	private static final MotionGround WALL_WITH_A_GATE =
		TestGround.heights((x, z) -> z >= 20 && z < 22 && Math.abs(x - 15) > 4 ? 4 : 0);
	private static final MotionGround BRIDGE =
		TestGround.heights((x, z) -> z >= 20 && z < 50 && Math.abs(x - 1) > 3 ? -10 : 0);

	private static final class Tank {
		private final int id;
		private final VehicleDriver driver;
		private final Vec3d goal;
		private CraftMotion motion;
		private int still;
		private int longestStop;

		private Tank(int id, Vec3d from, double yaw, Vec3d goal) {
			this.id = id;
			this.goal = goal;
			motion = CraftMotion.at(from, yaw);
			driver = new VehicleDriver(id, WIDTH, LENGTH, TANK);
		}

		private void step(MotionGround ground, List<VehicleDriver.Other> others) {
			CraftMotion before = motion;
			motion = MOVEMENT.step(motion, driver.steer(motion, goal, Optional.empty(), others, TANK, ground), TANK, ground);
			boolean stands = before.position().equals(motion.position()) && before.yaw() == motion.yaw();
			still = stands && !hasArrived() ? still + 1 : 0;
			longestStop = Math.max(longestStop, still);
		}

		private VehicleDriver.Other seen() {
			return new VehicleDriver.Other(id, motion.position(), motion.yaw(), LENGTH);
		}

		private boolean hasArrived() {
			return motion.position().subtract(goal).horizontalLength() <= VehicleDriver.ARRIVED + 0.5;
		}
	}

	private static Tank drive(Vec3d goal, MotionGround ground, int ticks) {
		Tank tank = new Tank(1, Vec3d.ZERO, 0, goal);
		for (int i = 0; i < ticks; i++) {
			tank.step(ground, List.of());
		}
		return tank;
	}

	@Test
	void tankDrivesToItsPlace() {
		assertTrue(drive(new Vec3d(-30, 0, -30), TestGround.flat(), 400).hasArrived());
	}

	@Test
	void tankGoesThroughTheGate() {
		Tank tank = drive(new Vec3d(0, 0, 40), WALL_WITH_A_GATE, 500);
		assertTrue(tank.hasArrived(), "at " + tank.motion);
		assertTrue(tank.longestStop < LONGEST_STOP, "stopped for " + tank.longestStop);
	}

	@Test
	void pathDoesNotUseAGapThatIsTooNarrow() {
		MotionGround narrow = TestGround.heights((x, z) -> z >= 20 && z < 22 && Math.abs(x - 1) > 1 && x < 30 ? 4 : 0);
		VehiclePath.Route route = VehiclePath.find(narrow, Vec3d.ZERO, new Vec3d(0, 0, 40), SIZE, List.of());
		assertTrue(route.complete());
		assertTrue(route.points().stream().anyMatch(point -> point.x() > 30));
	}

	@Test
	void pathDoesNotCrossDeepWater() {
		MotionGround river = TestGround.depths((x, z) -> z >= 20 && z < 26 && x < 30 ? 3 : 0);
		VehiclePath.Route route = VehiclePath.find(river, Vec3d.ZERO, new Vec3d(0, 0, 40), SIZE, List.of());
		assertTrue(route.points().stream().allMatch(point -> river.waterDepth(point.x(), point.z()) == 0));
	}

	@Test
	void noWayGivesTheNearestPlace() {
		MotionGround canyon = TestGround.heights((x, z) -> z >= 20 && z < 40 ? -10 : 0);
		VehiclePath.Route route = VehiclePath.find(canyon, Vec3d.ZERO, new Vec3d(0, 0, 60), SIZE, List.of());
		assertFalse(route.complete());
		assertTrue(route.points().stream().allMatch(point -> point.z() < 20));
	}

	@Test
	void twoTanksOnABridgeSolveIt() {
		Tank first = new Tank(1, new Vec3d(1, 0, 5), 0, new Vec3d(1, 0, 75));
		Tank second = new Tank(2, new Vec3d(1, 0, 65), 180, new Vec3d(1, 0, -5));
		for (int i = 0; i < 2400; i++) {
			first.step(BRIDGE, List.of(second.seen()));
			second.step(BRIDGE, List.of(first.seen()));
			double apart = first.motion.position().subtract(second.motion.position()).horizontalLength();
			assertTrue(apart > WIDTH - 0.5, "the tanks touch at step " + i);
		}
		assertTrue(first.hasArrived(), "first at " + first.motion);
		assertTrue(second.hasArrived(), "second at " + second.motion);
	}

	@Test
	void standingTankTurnsItsFrontToTheDanger() {
		VehicleDriver driver = new VehicleDriver(1, WIDTH, LENGTH, TANK);
		CraftMotion motion = CraftMotion.at(Vec3d.ZERO, 0);
		for (int i = 0; i < 60; i++) {
			motion = MOVEMENT.step(motion, driver.steer(motion, Vec3d.ZERO, Optional.of(new Vec3d(-30, 0, 0)), List.of(),
				TANK, TestGround.flat()), TANK, TestGround.flat());
		}
		assertEquals(90, motion.yaw(), 1);
		assertEquals(Vec3d.ZERO, motion.position());
	}
}
