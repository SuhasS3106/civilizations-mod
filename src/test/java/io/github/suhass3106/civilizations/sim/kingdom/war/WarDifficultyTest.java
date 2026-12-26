package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.tactic.Commander;
import org.junit.jupiter.api.Test;

class WarDifficultyTest {
	@Test
	void worldWithoutAValueIsNormal() {
		assertEquals(WarDifficulty.NORMAL, WarDifficulty.of(new CivWorldState()));
	}

	@Test
	void unknownWordIsNormal() {
		CivWorldState state = new CivWorldState();
		state.military.switches.put(WarDifficulty.KEY, "unknown_level");
		assertEquals(WarDifficulty.NORMAL, WarDifficulty.of(state));
	}

	@Test
	void valueSurvivesSaveAndLoad() {
		CivWorldState state = new CivWorldState();
		WarDifficulty.HARD.set(state);
		var encoded = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertEquals(WarDifficulty.HARD, WarDifficulty.of(loaded));
	}

	@Test
	void normalKeepsTheOldLimits() {
		assertEquals(0.0, WarDifficulty.NORMAL.addedChance(), 1e-6);
		assertEquals(10, WarDifficulty.NORMAL.quietDays());
		assertEquals(1, WarDifficulty.NORMAL.choice());
		assertEquals(100L, WarDifficulty.NORMAL.nearTicks());
		assertEquals(1200L, WarDifficulty.NORMAL.farTicks());
		assertEquals(10, WarDifficulty.NORMAL.fear());
		assertEquals(0.6, KingWar.NEEDED_CHANCE, 1e-6);
		assertEquals(0.5, KingWar.AGGRESSIVE_CHANCE, 1e-6);
		assertEquals(0.4, KingWar.SIEGE_CHANCE, 1e-6);
		assertEquals(0.9, KingWar.CHANCE_AGAINST_A_LATER_ERA, 1e-6);
		assertEquals(Commander.NEAR_TICKS, WarDifficulty.NORMAL.nearTicks());
		assertEquals(Commander.FAR_TICKS, WarDifficulty.NORMAL.farTicks());
	}
}
