package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.air.Runway.Request;
import io.github.suhass3106.civilizations.sim.military.air.Runway.Use;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunwayTest {
	private static final Request EARLY_START = new Request(1, Use.TAKE_OFF, 50, 0);
	private static final Request LATE_START = new Request(2, Use.TAKE_OFF, 10, 5);
	private static final Request FULL_TANK = new Request(3, Use.LAND, 900, 10);
	private static final Request LOW_TANK = new Request(4, Use.LAND, 40, 20);

	private static int next(Request... waiting) {
		return Runway.next(List.of(waiting), false).orElseThrow().craftId();
	}

	@Test
	void landingHasPriorityOverTakeOff() {
		assertEquals(3, next(EARLY_START, FULL_TANK));
	}

	@Test
	void lowestFuelLandsFirst() {
		assertEquals(4, next(FULL_TANK, LOW_TANK));
	}

	@Test
	void firstRequestTakesOffFirst() {
		assertEquals(1, next(LATE_START, EARLY_START));
	}

	@Test
	void damagedRunwayStopsFlights() {
		assertTrue(Runway.next(List.of(LOW_TANK), true).isEmpty());
	}
}
