package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Time;
import org.junit.jupiter.api.Test;

class FatigueTest {
	@Test
	void eachDayAfterTheThirdIsAStage() {
		assertEquals(0, Fatigue.stage(3 * Time.DAY - 1));
		assertEquals(Fatigue.SLOW_HEALING, Fatigue.stage(3 * Time.DAY));
		assertEquals(Fatigue.SLOW, Fatigue.stage(4 * Time.DAY));
		assertEquals(Fatigue.WEAK, Fatigue.stage(5 * Time.DAY));
		assertEquals(Fatigue.HURT, Fatigue.stage(6 * Time.DAY));
		assertEquals(Fatigue.HURT, Fatigue.stage(60 * Time.DAY));
	}

	@Test
	void damageStopsAtSixHealth() {
		assertEquals(1, Fatigue.damage(Fatigue.HURT, 20));
		assertEquals(0.5f, Fatigue.damage(Fatigue.HURT, 6.5f));
		assertEquals(0, Fatigue.damage(Fatigue.HURT, 6));
		assertEquals(0, Fatigue.damage(Fatigue.HURT, 2));
		assertEquals(0, Fatigue.damage(Fatigue.WEAK, 20));
	}
}
