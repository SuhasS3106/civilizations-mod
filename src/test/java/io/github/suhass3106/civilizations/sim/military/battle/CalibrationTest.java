package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.battle.Calibration.ClassValues;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.Values;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CalibrationTest {
	private static final List<Double> DISTANCES = List.of(10.0, 20.0, 30.0, 40.0, 50.0);
	private static final Values BOW = new Values(1, List.of(0.9, 0.7, 0.5, 0.3, 0.1), 0.3, 5, 1, 100);
	private static final Values GUN = new Values(1, List.of(0.8, 0.8, 0.8, 0.8, 0.8), 0, 5, 1, 100);

	@Test
	void hitChanceBetweenTwoDistances() {
		assertEquals(0.8, BOW.hitChanceAt(15, DISTANCES), 1e-9);
		assertEquals(0.9, BOW.hitChanceAt(2, DISTANCES), 1e-9);
		assertEquals(0.1, BOW.hitChanceAt(90, DISTANCES), 1e-9);
		assertEquals(0.9, BOW.hitChanceAt(90, List.of()), 1e-9);
	}

	@Test
	void unknownClassUsesTheNearestKnownClassAndLogs() {
		List<String> log = new ArrayList<>();
		Calibration calibration = new Calibration(Map.of(
			WeaponClass.BOW, new ClassValues(Set.of(Zone.AIR), Map.of(Ground.OPEN, BOW)),
			WeaponClass.FIREARM, new ClassValues(Set.of(Zone.FRONT), Map.of(Ground.OPEN, GUN))), log::add);
		assertSame(GUN, calibration.of(WeaponClass.CANNON, Ground.OPEN));
		assertSame(BOW, calibration.of(WeaponClass.CLOSE_COMBAT, Ground.FOREST));
		assertTrue(calibration.reaches(WeaponClass.BOW, Zone.AIR));
		assertFalse(calibration.reaches(WeaponClass.CANNON, Zone.AIR));
		assertEquals(WeaponClass.values().length - 2, log.size());
	}
}
