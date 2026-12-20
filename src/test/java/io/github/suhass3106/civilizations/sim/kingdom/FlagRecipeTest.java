package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.FlagRecipe.Kind;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRecipe.Slot;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FlagRecipeTest {
	private static List<Slot> flag(int count) {
		return List.of(
				new Slot(Kind.IRON, count), new Slot(Kind.BREAD, count), new Slot(Kind.IRON, count),
				new Slot(Kind.BREAD, count), new Slot(Kind.GOLD, count), new Slot(Kind.BREAD, count),
				new Slot(Kind.LOG, count), new Slot(Kind.LOG, count), new Slot(Kind.LOG, count));
	}

	private static List<Slot> with(int index, Slot slot) {
		List<Slot> grid = new ArrayList<>(flag(16));
		grid.set(index, slot);
		return grid;
	}

	@Test
	void sixteenOfEachMatches() {
		assertTrue(FlagRecipe.matches(flag(16), 16));
	}

	@Test
	void fifteenInOneSlotDoesNot() {
		assertFalse(FlagRecipe.matches(with(4, new Slot(Kind.GOLD, 15)), 16));
	}

	@Test
	void wrongLayoutDoesNot() {
		assertFalse(FlagRecipe.matches(with(0, new Slot(Kind.BREAD, 16)), 16));
	}

	@Test
	void mixedLogsMatch() {
		List<Slot> grid = List.of(
				new Slot(Kind.IRON, 16), new Slot(Kind.BREAD, 16), new Slot(Kind.IRON, 16),
				new Slot(Kind.BREAD, 16), new Slot(Kind.GOLD, 16), new Slot(Kind.BREAD, 16),
				new Slot(Kind.LOG, 8), new Slot(Kind.LOG, 8), new Slot(Kind.LOG, 16));
		assertTrue(FlagRecipe.matches(grid, 8));
		assertFalse(FlagRecipe.matches(grid, 16));
	}

	@Test
	void moreThanNeededMatches() {
		assertTrue(FlagRecipe.matches(with(4, new Slot(Kind.GOLD, 40)), 16));
	}

	@Test
	void emptySlotDoesNot() {
		assertFalse(FlagRecipe.matches(with(8, new Slot(Kind.EMPTY, 0)), 16));
	}

	@Test
	void wrongSizeDoesNot() {
		assertFalse(FlagRecipe.matches(flag(16).subList(0, 8), 16));
	}
}
