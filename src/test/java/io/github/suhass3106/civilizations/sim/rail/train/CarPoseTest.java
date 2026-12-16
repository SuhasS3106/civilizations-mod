package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CarPoseTest {
	static RouteChain line(Vec3d from, Vec3d to) {
		return new RouteChain(List.of(new RailSpline(List.of(CubicBezier3D.line(from, to)))), List.of(false));
	}

	static RouteChain circle(double radius) {
		List<CubicBezier3D> parts = new ArrayList<>();
		int steps = 360;
		for (int i = 0; i < steps / 2; i++) {
			parts.add(CubicBezier3D.line(onCircle(radius, i, steps), onCircle(radius, i + 1, steps)));
		}
		return new RouteChain(List.of(new RailSpline(parts)), List.of(false));
	}

	private static Vec3d onCircle(double radius, int i, int steps) {
		double a = 2 * Math.PI * i / steps;
		return new Vec3d(radius * Math.sin(a), 64, radius - radius * Math.cos(a));
	}

	@Test
	void straightEastFacesEast() {
		CarPose pose = CarPose.of(line(new Vec3d(0, 64, 0), new Vec3d(100, 64, 0)), 50, 2.8);
		assertEquals(-90f, pose.yaw(), 1e-4f);
		assertEquals(0f, pose.pitch(), 1e-4f);
		assertEquals(50, pose.position().x(), 1e-6);
	}

	@Test
	void slopeGivesPitch() {
		CarPose pose = CarPose.of(line(new Vec3d(0, 64, 0), new Vec3d(100, 74, 0)), 50, 2.8);
		assertEquals((float) -Math.toDegrees(Math.atan(0.1)), pose.pitch(), 1e-4f);
	}

	@Test
	void carAcrossTwoEdgesSitsOnTheChord() {
		RailSpline first = new RailSpline(List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(10, 64, 0))));
		RailSpline second = new RailSpline(List.of(CubicBezier3D.line(new Vec3d(10, 64, 0), new Vec3d(10, 64, 10))));
		CarPose pose = CarPose.of(new RouteChain(List.of(first, second), List.of(false, false)), 10, 2);
		assertEquals(9, pose.position().x(), 1e-6);
		assertEquals(1, pose.position().z(), 1e-6);
	}

	@Test
	void coachOnTheTightestCurveSitsOnTheChord() {
		double radius = 24;
		RouteChain chain = circle(radius);
		CarPose pose = CarPose.of(chain, 20, CarKind.COACH.halfWheelbase());
		Vec3d centre = new Vec3d(0, 64, radius);
		double inside = radius - pose.position().subtract(centre).length();
		double halfWheelbase = CarKind.COACH.halfWheelbase();
		assertEquals(halfWheelbase * halfWheelbase / (2 * radius), inside, 0.005);
	}

	@Test
	void toWorldMovesAlongTheCar() {
		CarPose pose = CarPose.of(line(new Vec3d(0, 64, 0), new Vec3d(100, 64, 0)), 50, 2.8);
		Vec3d front = pose.toWorld(2, 1, 0);
		assertEquals(52, front.x(), 1e-6);
		assertEquals(65, front.y(), 1e-6);
		Vec3d right = pose.toWorld(0, 0, 1);
		assertEquals(1, right.z(), 1e-6);
	}

	@Test
	void behindTheStartExtendsTheLine() {
		CarPose pose = CarPose.of(line(new Vec3d(0, 64, 0), new Vec3d(100, 64, 0)), -5, 2);
		assertEquals(-5, pose.position().x(), 1e-6);
	}
}
