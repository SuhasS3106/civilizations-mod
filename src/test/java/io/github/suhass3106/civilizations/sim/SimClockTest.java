package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SimClockTest {
	@Test
	void firstReadingStartsAtWorldTime() {
		assertEquals(500, new SimClock().simTime(500));
	}

	@Test
	void clockGoingBackNeverMovesSimTimeBack() {
		SimClock clock = new SimClock();
		clock.simTime(240000);
		assertEquals(240000, clock.simTime(0));
		assertEquals(240100, clock.simTime(100));
	}

	@Test
	void clockStartingAtSimTimeContinuesFromThereWhateverTheWorldTime() {
		SimClock clock = SimClock.startingAt(5000);
		assertEquals(5000, clock.simTime(100));
		assertEquals(5001, clock.simTime(101));
		assertEquals(5000, SimClock.startingAt(5000).simTime(900000));
	}

	@Test
	void pauseHoldsSimTime() {
		SimClock clock = new SimClock();
		clock.simTime(0);
		clock.pause();
		assertEquals(0, clock.simTime(5000));
		clock.resume();
		assertEquals(20, clock.simTime(5020));
	}

	@Test
	void forwardJumpIsReportedInFullAndSimulationCapsIt() {
		SimClock clock = new SimClock();
		clock.simTime(0);
		long jumped = clock.simTime(10 * 24000L);
		assertEquals(10 * 24000L, jumped);
		CivWorldState state = new CivWorldState();
		new Simulation(SimConfig.defaults()).advanceAtMostOneDay(state, jumped);
		assertEquals(24000L, state.lastTick);
	}

	@Test
	void fourArgumentConstructorRestoresAllValues() {
		SimClock clock = new SimClock(500, 1200, true, true);
		assertEquals(500, clock.offset());
		assertEquals(1200, clock.lastWorld());
		assertTrue(clock.started());
		assertTrue(clock.paused());
		assertEquals(1200 + 500, clock.simTime(1200));
	}

	@Test
	void advanceAddsTicks() {
		SimClock clock = new SimClock();
		clock.simTime(0);
		clock.advance(72000);
		assertEquals(72000, clock.simTime(0));
		assertThrows(IllegalArgumentException.class, () -> clock.advance(-1));
	}
}
