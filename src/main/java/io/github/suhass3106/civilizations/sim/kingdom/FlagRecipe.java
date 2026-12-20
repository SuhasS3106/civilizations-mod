package io.github.suhass3106.civilizations.sim.kingdom;

import java.util.List;

public final class FlagRecipe {
	public enum Kind { IRON, GOLD, BREAD, LOG, OTHER, EMPTY }

	public record Slot(Kind kind, int count) {
	}

	private static final List<Kind> LAYOUT = List.of(
			Kind.IRON, Kind.BREAD, Kind.IRON,
			Kind.BREAD, Kind.GOLD, Kind.BREAD,
			Kind.LOG, Kind.LOG, Kind.LOG);

	private FlagRecipe() {
	}

	public static boolean matches(List<Slot> grid, int perSlot) {
		if (grid.size() != LAYOUT.size()) {
			return false;
		}
		for (int i = 0; i < LAYOUT.size(); i++) {
			Slot slot = grid.get(i);
			if (slot.kind() != LAYOUT.get(i) || slot.count() < perSlot) {
				return false;
			}
		}
		return true;
	}
}
