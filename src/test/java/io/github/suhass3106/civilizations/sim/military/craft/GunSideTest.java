package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class GunSideTest {
	@Test
	void sideFollowsTheTurnToTheTarget() {
		assertEquals(Optional.of(GunSide.RIGHT), GunSide.of(0, 90));
		assertEquals(Optional.of(GunSide.LEFT), GunSide.of(0, -90));
		assertEquals(Optional.of(GunSide.LEFT), GunSide.of(170, 80));
		assertEquals(Optional.of(GunSide.RIGHT), GunSide.of(170, -100));
	}

	@Test
	void noGunLooksForwardOrBack() {
		assertEquals(Optional.empty(), GunSide.of(30, 30));
		assertEquals(Optional.empty(), GunSide.of(30, -150));
	}
}
