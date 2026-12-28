package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DroneLinkTest {
	@Test
	void fullSignalToTwoHundredBlocks() {
		assertEquals(1.0, DroneLink.signal(0), 1e-6);
		assertEquals(1.0, DroneLink.signal(200), 1e-6);
	}

	@Test
	void halfSignalAt250() {
		assertEquals(0.5, DroneLink.signal(250), 1e-6);
	}

	@Test
	void noSignalAt300() {
		assertEquals(0.0, DroneLink.signal(300), 1e-6);
		assertTrue(DroneLink.isLost(DroneLink.signal(300)));
		assertEquals(0.0, DroneLink.signal(350), 1e-6);
	}

	@Test
	void weakBelow25Percent() {
		assertTrue(DroneLink.isWeak(DroneLink.signal(276)));
		assertFalse(DroneLink.isWeak(DroneLink.signal(274)));
	}

	@Test
	void fourMinutesOfFlight() {
		int charge = DroneLink.FULL;
		for (int i = 0; i < 4800; i++) {
			charge = DroneLink.charge(charge, true, false);
		}
		assertEquals(0, charge);
		assertTrue(DroneLink.isLow(charge));
	}

	@Test
	void twoMinutesToCharge() {
		int charge = 0;
		for (int i = 0; i < 2400; i++) {
			charge = DroneLink.charge(charge, false, true);
		}
		assertEquals(DroneLink.FULL, charge);
		assertFalse(DroneLink.isLow(charge));
	}
}
