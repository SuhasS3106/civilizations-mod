package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.construction.ExecutionBudget.ExecutionSettings;
import org.junit.jupiter.api.Test;

class ExecutionBudgetTest {
	private static final ExecutionSettings SETTINGS = new ExecutionSettings(64, 10, 64, 4);

	@Test
	void farUsesCatchUpBudget() {
		assertEquals(64, ExecutionBudget.itemsThisTick(200, false, 2, 5, SETTINGS));
	}

	@Test
	void nearPacesOnePerInterval() {
		assertEquals(2, ExecutionBudget.itemsThisTick(10, true, 2, 20, SETTINGS));
		assertEquals(0, ExecutionBudget.itemsThisTick(10, true, 2, 21, SETTINGS));
	}

	@Test
	void nearLargeBacklogGoesFaster() {
		assertEquals(2, ExecutionBudget.itemsThisTick(100, true, 2, 22, SETTINGS));
		assertEquals(0, ExecutionBudget.itemsThisTick(100, true, 2, 23, SETTINGS));
	}

	@Test
	void emptyIsZero() {
		assertEquals(0, ExecutionBudget.itemsThisTick(0, false, 2, 10, SETTINGS));
		assertEquals(0, ExecutionBudget.itemsThisTick(0, true, 2, 10, SETTINGS));
	}

	@Test
	void noBuildersStillMoves() {
		assertEquals(1, ExecutionBudget.itemsThisTick(10, true, 0, 10, SETTINGS));
	}
}
