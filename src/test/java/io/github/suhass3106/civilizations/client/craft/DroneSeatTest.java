package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.client.craft.DroneSeat.Nose;
import org.junit.jupiter.api.Test;

class DroneSeatTest {
	private static final double CLOSE = 1e-6;

	private static Nose after(Nose nose, int ticks, double yaw, double pitch) {
		Nose now = nose;
		for (int i = 0; i < ticks; i++) {
			now = now.towards(yaw, pitch);
		}
		return now;
	}

	@Test
	void theDroneTurnsToTheMouse() {
		Nose nose = after(new Nose(0, 0), 20, 90, 20);
		assertEquals(90, nose.yaw(), CLOSE);
		assertEquals(20, nose.pitch(), CLOSE);
	}

	@Test
	void itTakesTheShortWayAround() {
		assertEquals(-175, new Nose(170, 0).towards(-170, 0).yaw(), CLOSE);
	}

	@Test
	void theServerAcceptsTheStepAndTheSteepestLook() {
		Nose first = new Nose(0, 0).towards(180, 90);
		assertEquals(15, Math.abs(first.yaw()), CLOSE);
		assertEquals(10, first.pitch(), CLOSE);
		assertEquals(35, after(first, 20, 180, 90).pitch(), CLOSE);
	}
}
