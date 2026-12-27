package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class RailMovementTest {
	private static final MovementProfile PROFILE = new MovementProfile("rail", 0, 0.65, 0.02, 3, 1, 0);
	private static final RailMovement TRAIN = new RailMovement(18);
	private static final CubicBezier3D STRAIGHT = CubicBezier3D.line(new Vec3d(0, 0, 0), new Vec3d(0, 0, 60));
	private static final CubicBezier3D CURVE = new CubicBezier3D(new Vec3d(0, 0, 60), new Vec3d(0, 0, 87),
		new Vec3d(-23, 0, 110), new Vec3d(-50, 0, 110));
	private static final CubicBezier3D ONWARD = CubicBezier3D.line(new Vec3d(0, 0, 60), new Vec3d(0, 0, 140));

	private static MotionGround ground(List<List<CubicBezier3D>> lines) {
		return new MotionGround() {
			@Override
			public double height(double x, double z) {
				return 40;
			}

			@Override
			public double waterDepth(double x, double z) {
				return 0;
			}

			@Override
			public boolean ready(int chunkX, int chunkZ) {
				return true;
			}

			@Override
			public RailTrack rails() {
				return new RailTrack(lines);
			}
		};
	}

	private static CraftMotion drive(CraftMotion from, double power, double turn, int ticks, MotionGround ground) {
		CraftMotion now = from;
		for (int tick = 0; tick < ticks; tick++) {
			CraftMotion next = TRAIN.step(now, new CraftControl(power, turn, 0, 0, false), PROFILE, ground);
			assertTrue(MotionCheck.accepts(now, next, PROFILE, 1), "the server refuses " + now + " to " + next);
			now = next;
		}
		return now;
	}

	@Test
	void trainFollowsTheCurve() {
		MotionGround ground = ground(List.of(List.of(STRAIGHT), List.of(CURVE)));
		CraftMotion end = drive(CraftMotion.at(new Vec3d(0, 0, 20), 0), 1, 0, 220, ground);
		assertEquals(90, end.yaw(), 8);
		assertEquals(0, ground.rails().nearest(end.position(), 5).orElseThrow().distance(), 0.05);
	}

	@Test
	void trainStopsAtTheEndOfTheRails() {
		MotionGround ground = ground(List.of(List.of(STRAIGHT)));
		CraftMotion end = drive(CraftMotion.at(new Vec3d(0, 0, 20), 0), 1, 0, 300, ground);
		assertEquals(0, end.speed());
		assertTrue(end.position().z() > 50 && end.position().z() <= 55, "it stops at " + end.position().z());
		CraftMotion back = drive(end, -1, 0, 60, ground);
		assertTrue(back.position().z() < end.position().z() - 10, "it does not go back");
	}

	@Test
	void trainDoesNotTurnOnTheSpot() {
		MotionGround ground = ground(List.of(List.of(STRAIGHT)));
		CraftMotion end = drive(CraftMotion.at(new Vec3d(0, 0, 30), 0), 0, 1, 40, ground);
		assertEquals(0, end.yaw(), 1e-6);
		assertEquals(30, end.position().z(), 1e-6);
	}

	@Test
	void trainWithoutRailsDoesNotMove() {
		CraftMotion start = CraftMotion.at(new Vec3d(20, 0, 30), 45);
		assertEquals(start, drive(start, 1, 1, 40, ground(List.of(List.of(STRAIGHT)))));
	}

	@Test
	void driverChoosesTheLineAtASwitch() {
		MotionGround ground = ground(List.of(List.of(STRAIGHT), List.of(CURVE), List.of(ONWARD)));
		CraftMotion start = CraftMotion.at(new Vec3d(0, 0, 20), 0);
		assertEquals(0, drive(start, 1, 0, 170, ground).position().x(), 0.05);
		assertTrue(drive(start, 1, 1, 170, ground).position().x() < -5, "the train does not take the curve");
	}

	@Test
	void trainSettlesOnTheNearestRail() {
		MotionGround ground = ground(List.of(List.of(STRAIGHT)));
		CraftMotion near = CraftMotion.at(new Vec3d(2.5, 0, 30), 160);
		CraftMotion placed = TRAIN.settle(near, ground.rails(), RailMovement.REACH).orElseThrow();
		assertEquals(0, placed.position().x(), 1e-3);
		assertEquals(180, Math.abs(placed.yaw()), 1e-3);
		assertTrue(TRAIN.settle(CraftMotion.at(new Vec3d(3.5, 0, 30), 0), ground.rails(), RailMovement.REACH).isEmpty());
	}

	@Test
	void computerDrivesTheTrainToThePlaceNearestToItsGoal() {
		MotionGround ground = ground(List.of(List.of(STRAIGHT)));
		CraftMotion now = CraftMotion.at(new Vec3d(0, 0, 45), 0);
		for (int tick = 0; tick < 400; tick++) {
			now = TRAIN.step(now, RailMovement.steer(now, new Vec3d(12, 0, 15), PROFILE), PROFILE, ground);
		}
		assertEquals(15, now.position().z(), 4);
		assertEquals(0, now.speed(), 1e-6);
	}
}
