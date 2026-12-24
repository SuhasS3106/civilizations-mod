package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.Morale.MoraleInput;
import org.junit.jupiter.api.Test;

class MoraleTest {
	private static double losses(double part) {
		return Morale.change(MoraleInput.losses(part, false, false, 1));
	}

	@Test
	void lossesDecreaseMorale() {
		assertEquals(0, Morale.change(MoraleInput.NOTHING));
		assertTrue(losses(0.2) < losses(0.1));
		assertTrue(Morale.change(MoraleInput.losses(0.2, false, false, 3)) < losses(0.2));
	}

	@Test
	void deadLeaderCosts15() {
		assertEquals(-15, Morale.change(MoraleInput.losses(0, true, false, 1)));
	}

	@Test
	void enemiesOnTwoSidesCost10() {
		assertEquals(-10, Morale.change(new MoraleInput(0, false, true, false, false, false, 1)));
	}

	@Test
	void playerLeaderAdds10() {
		assertEquals(10, Morale.change(new MoraleInput(0, false, false, true, false, false, 1)));
	}

	@Test
	void winAdds10() {
		assertEquals(10, Morale.change(new MoraleInput(0, false, false, false, true, false, 1)));
	}

	@Test
	void holdOrderDelaysTheBreakButDoesNotStopIt() {
		double free = 100 + losses(0.65);
		double holding = 100 + Morale.change(MoraleInput.losses(0.65, false, true, 1));
		assertEquals(Morale.State.BROKEN, Morale.state(free));
		assertEquals(Morale.State.SHAKEN, Morale.state(holding));
		assertEquals(Morale.State.BROKEN, Morale.state(100 + Morale.change(MoraleInput.losses(0.9, false, true, 1))));
	}

	@Test
	void limitsAre40And20() {
		assertEquals(Morale.State.STEADY, Morale.state(40));
		assertEquals(Morale.State.SHAKEN, Morale.state(39.9));
		assertEquals(Morale.State.SHAKEN, Morale.state(20));
		assertEquals(Morale.State.BROKEN, Morale.state(19.9));
	}
}
