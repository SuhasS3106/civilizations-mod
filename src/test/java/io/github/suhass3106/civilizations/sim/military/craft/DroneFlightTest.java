package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

final class DroneFlightTest {
	private static MotionGround hillGround() {
		return new MotionGround() {
			@Override
			public double height(double x, double z) {
				if (x > 20 && x < 40) {
					return 80.0;
				}
				return 64.0;
			}

			@Override
			public double waterDepth(double x, double z) {
				return 0;
			}

			@Override
			public boolean ready(int chunkX, int chunkZ) {
				return true;
			}
		};
	}

	@Test
	void itFliesBackAboveTheHills() {
		MotionGround ground = hillGround();
		Vec3d start = new Vec3d(0, 64, 0);
		CraftMotion now = new CraftMotion(new Vec3d(60, 74, 0), 0, 0, 0, 0);
		for (int i = 0; i < 400; i++) {
			now = DroneFlight.back(now, start, ground);
			double horizontal = Math.hypot(now.position().x() - start.x(), now.position().z() - start.z());
			if (horizontal > 1.0 && now.position().x() > 21 && now.position().x() < 39) {
				double clearance = now.position().y() - ground.height(now.position().x(), now.position().z());
				assertTrue(clearance >= 7.5, "clearance over hill was " + clearance);
			}
		}
		assertTrue(now.position().subtract(start).length() < 0.5);
	}

	@Test
	void itStandsAtItsStartPlace() {
		MotionGround ground = hillGround();
		Vec3d start = new Vec3d(0, 64, 0);
		CraftMotion now = new CraftMotion(new Vec3d(30, 72, 0), 0, 0, 0, 0.4);
		for (int i = 0; i < 300; i++) {
			now = DroneFlight.back(now, start, ground);
		}
		assertTrue(now.position().subtract(start).length() < 0.5);
		assertEquals(0.0, now.speed(), 1e-6);
	}
}
