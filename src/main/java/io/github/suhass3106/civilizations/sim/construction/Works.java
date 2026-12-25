package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.economy.Recipe;
import java.util.List;

public record Works(long cartridgesPerDay, long shellsPerDay, String post, double columnHealth, List<Recipe> recipes) {
	public static final String NO_POST = "";
	public static final double USUAL_COLUMN_HEALTH = 4;
	public static final Works NONE = new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH, List.of());

	public Works {
		recipes = List.copyOf(recipes);
	}

	public static Works arsenal(long cartridgesPerDay, long shellsPerDay) {
		return new Works(cartridgesPerDay, shellsPerDay, NO_POST, USUAL_COLUMN_HEALTH, List.of());
	}

	public static Works post(String unitId) {
		return new Works(0, 0, unitId, USUAL_COLUMN_HEALTH, List.of());
	}

	public static Works wall(double columnHealth) {
		return new Works(0, 0, NO_POST, columnHealth, List.of());
	}

	public static Works factory(Recipe... recipes) {
		return new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH, List.of(recipes));
	}

	public boolean hasAPost() {
		return !post.isEmpty();
	}
}
