package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class Vec3dTest {
	private static final Vec3d HERE = new Vec3d(0, 0, 0);
	private static final Vec3d THERE = new Vec3d(3, 99, 4);

	@Test
	void horizontalDistanceIgnoresTheHeight() {
		assertEquals(5, HERE.horizontalDistance(THERE));
		assertEquals(5, THERE.horizontalDistance(HERE));
	}

	@Test
	void horizontalDistanceAlsoTakesNumbers() {
		assertEquals(5, Vec3d.horizontalDistance(1, 2, 4, -2));
	}

	@Test
	void yawIsZeroToTheSouthAndNinetyToTheWest() {
		assertEquals(0, HERE.yawTo(new Vec3d(0, 0, 5)));
		assertEquals(90, HERE.yawTo(new Vec3d(-5, 0, 0)));
	}
}
