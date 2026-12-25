package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GateOpeningTest {
	private static final Pos CORNER = new Pos(10, 64, 20);

	private static Set<Pos> opening(boolean alongX, int width, int height) {
		return new HashSet<>(new Gate(1, 1, CORNER, alongX, width, height, false, 0).blocks());
	}

	@Test
	void anOpeningOf5By6IsFoundFromEachBlock() {
		for (boolean alongX : new boolean[] {true, false}) {
			Set<Pos> free = opening(alongX, 5, 6);
			for (Pos start : free) {
				assertEquals(new GateOpening.Found(CORNER, 5, 6), GateOpening.find(free::contains, start, alongX));
			}
		}
	}

	@Test
	void theLargestOpeningIs9By9() {
		assertEquals(new GateOpening.Found(CORNER, 9, 9),
			GateOpening.find(opening(true, 9, 9)::contains, CORNER, true));
		assertEquals(new GateOpening.Refused(GateOpening.TOO_LARGE),
			GateOpening.find(opening(true, 10, 3)::contains, CORNER, true));
		assertEquals(new GateOpening.Refused(GateOpening.TOO_LARGE),
			GateOpening.find(opening(true, 3, 10)::contains, CORNER, true));
	}

	@Test
	void anOpeningWithAHoleInItsFrameIsRefused() {
		Set<Pos> free = opening(true, 5, 6);
		free.add(CORNER.offset(5, 3, 0));
		assertEquals(new GateOpening.Refused(GateOpening.NOT_CLOSED), GateOpening.find(free::contains, CORNER, true));
	}

	@Test
	void anOpeningWithABlockInItIsRefused() {
		Set<Pos> free = opening(true, 5, 6);
		free.remove(CORNER.offset(2, 2, 0));
		assertEquals(new GateOpening.Refused(GateOpening.NOT_CLOSED), GateOpening.find(free::contains, CORNER, true));
	}

	@Test
	void aGateKnowsItsPlace() {
		Gate gate = new Gate(1, 1, CORNER, false, 5, 6, false, 0);
		assertEquals(new Vec3d(10.5, 67, 22.5), gate.middle());
		assertEquals(3, gate.distance(new Vec3d(14, 65, 22)), 1e-9);
		assertTrue(gate.covers(CORNER.offset(0, 5, 4)));
		assertFalse(gate.covers(CORNER.offset(1, 0, 0)));
	}
}
