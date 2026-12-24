package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import org.junit.jupiter.api.Test;

class PlaytestSwitchTest {
	private final CivWorldState state = new CivWorldState();

	@Test
	void switchDefaults() {
		assertEquals("hero", PlaytestSwitch.PLAYER_COMBAT.value(state));
		assertEquals("off", PlaytestSwitch.LONE_CAPTURE.value(state));
		assertEquals("rules", PlaytestSwitch.SOLDIER_BRAIN.value(state));
		assertEquals("ruined", PlaytestSwitch.NPC_PORTALS.value(state));
	}

	@Test
	void unknownValueIsRefusedAndASavedOneIsTheDefault() {
		assertThrows(IllegalArgumentException.class, () -> PlaytestSwitch.PLAYER_COMBAT.set(state, "easy"));
		state.military.switches.put("player_combat", "easy");
		assertEquals("hero", PlaytestSwitch.PLAYER_COMBAT.value(state));
	}
}
