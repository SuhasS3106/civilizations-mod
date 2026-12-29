package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class PlaceHistoryTest {
	private final PlaceHistory history = new PlaceHistory();

	private void drive(int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			history.add(new Vec3d(tick, 64, 0));
		}
	}

	@Test
	void givesThePlaceOfAnEarlierTick() {
		drive(30);
		assertEquals(new Vec3d(29, 64, 0), history.before(0));
		assertEquals(new Vec3d(25, 64, 0), history.before(4));
	}

	@Test
	void neverGoesBackMoreThanTheLimit() {
		drive(30);
		assertEquals(new Vec3d(29 - PlaceHistory.LONGEST, 64, 0), history.before(200));
	}

	@Test
	void aNewCraftGivesItsFirstPlace() {
		drive(2);
		assertEquals(new Vec3d(0, 64, 0), history.before(5));
	}

	@Test
	void aSlowConnectionSeesOlderPlaces() {
		assertEquals(3, PlaceHistory.ticksBehind(0));
		assertEquals(5, PlaceHistory.ticksBehind(100));
		assertEquals(PlaceHistory.LONGEST, PlaceHistory.ticksBehind(5000));
		assertEquals(3, PlaceHistory.ticksBehind(-1));
	}
}
