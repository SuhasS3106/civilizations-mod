package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class LobTest {
	private static final Vec3d FROM = new Vec3d(0, 70, 0);
	private static final double DRAG = 0.99;

	private static double nearest(Vec3d target) {
		Vec3d place = FROM;
		Vec3d velocity = Lob.velocity(FROM, target);
		double nearest = Double.MAX_VALUE;
		for (int tick = 0; tick < 200; tick++) {
			velocity = velocity.add(new Vec3d(0, -Lob.GRAVITY, 0)).scale(DRAG);
			place = place.add(velocity);
			nearest = Math.min(nearest, place.subtract(target).length());
		}
		return nearest;
	}

	@Test
	void theStoneComesDownOnTheTarget() {
		assertEquals(0, nearest(new Vec3d(40, 64, 20)), 0.01);
		assertEquals(0, nearest(new Vec3d(-10, 80, 0)), 0.01);
	}

	@Test
	void theStoneGoesUpFirst() {
		assertTrue(Lob.velocity(FROM, new Vec3d(40, 64, 0)).y() > 0);
	}
}
