package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import org.junit.jupiter.api.Test;

class FootUnitsTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();

	private static UnitType unit(String name) {
		return CATALOG.unit("civilizations:" + name).orElseThrow();
	}

	private static double damageInATick(String name) {
		CombatValues combat = CATALOG.combat("civilizations:" + name);
		return combat.attackDamage() / combat.attackInterval();
	}

	@Test
	void spearHasMoreReachThanASword() {
		assertTrue(CATALOG.combat("civilizations:spearman").reach() > CATALOG.combat("civilizations:swordsman").reach());
		assertTrue(damageInATick("spearman") < damageInATick("swordsman"));
	}

	@Test
	void militiaIsTheCheapestAndTheWeakest() {
		assertTrue(damageInATick("militia") < damageInATick("spearman"));
		assertTrue(price("militia") < price("spearman"));
	}

	private static int price(String name) {
		return unit(name).cost().goods().values().stream().mapToInt(Integer::intValue).sum();
	}

	@Test
	void scoutSeesTwoTimesAsFarAndIsTheFastest() {
		assertEquals(2, unit("scout").sightFactor());
		assertEquals(1, unit("spearman").sightFactor());
		assertTrue(unit("scout").movement().speed() > unit("swordsman").movement().speed());
	}

	@Test
	void kingsDoNotTrainMilitiaOrScouts() {
		assertEquals(0, unit("militia").npcShare());
		assertEquals(0, unit("scout").npcShare());
		assertEquals(1, unit("spearman").npcShare());
	}
}
