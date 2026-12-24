package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import org.junit.jupiter.api.Test;

class HitRulesTest {
	private static final double PERMITTED = 0.05;

	private static CombatValues armour(double armour, boolean shield) {
		return new CombatValues(20, 1, 20, 2, "", armour, 0, 0, 0, 0, shield);
	}

	private static HitResult first(double damage, CombatValues target) {
		return HitRules.apply(new Hit(damage, true, 0), target, 0, 0, false);
	}

	@Test
	void armourDecreasesTheDamage() {
		assertEquals(6.7, first(14, armour(20, false)).healthLost(), PERMITTED);
		assertEquals(1.9, first(6, armour(20, false)).healthLost(), PERMITTED);
		assertEquals(6, first(6, armour(0, false)).healthLost(), PERMITTED);
	}

	@Test
	void equalHitInTheProtectionTimeDoesNothing() {
		HitResult result = HitRules.apply(new Hit(6, true, 0), armour(0, false), 6, 15, false);
		assertEquals(new HitResult(0, false, true, 6, 15), result);
	}

	@Test
	void strongerHitDoesTheDifference() {
		HitResult result = HitRules.apply(new Hit(10, true, 0), armour(0, false), 6, 15, false);
		assertEquals(new HitResult(4, false, false, 10, 15), result);
	}

	@Test
	void protectionEndsAfterHalfOfTheTime() {
		assertEquals(6, HitRules.apply(new Hit(6, true, 0), armour(0, false), 6, 10, false).healthLost());
	}

	@Test
	void shieldStopsAFrontHitOnly() {
		HitResult front = HitRules.apply(new Hit(6, true, 0), armour(0, true), 0, 0, true);
		assertEquals(new HitResult(0, true, false, 0, HitRules.PROTECTION_TICKS), front);
		HitResult back = HitRules.apply(new Hit(6, false, 0), armour(0, true), 0, 0, true);
		assertFalse(back.blocked());
		assertEquals(6, back.healthLost());
		assertTrue(HitRules.apply(new Hit(6, true, 0), armour(0, false), 0, 0, true).healthLost() > 0);
	}
}
