package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.economy.Recipe;
import java.util.List;
import java.util.Optional;

public record Works(long cartridgesPerDay, long shellsPerDay, String post, double columnHealth, List<Recipe> recipes,
		Optional<RunwayPlan> runway, long energyPerDay, double radarRange) {
	public static final String NO_POST = "";
	public static final double USUAL_COLUMN_HEALTH = 4;
	public static final Works NONE = new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH, List.of(), Optional.empty(), 0, 0);

	public Works {
		recipes = List.copyOf(recipes);
	}

	public static Works arsenal(long cartridgesPerDay, long shellsPerDay) {
		return new Works(cartridgesPerDay, shellsPerDay, NO_POST, USUAL_COLUMN_HEALTH, List.of(), Optional.empty(), 0, 0);
	}

	public static Works post(String unitId) {
		return new Works(0, 0, unitId, USUAL_COLUMN_HEALTH, List.of(), Optional.empty(), 0, 0);
	}

	public static Works wall(double columnHealth) {
		return new Works(0, 0, NO_POST, columnHealth, List.of(), Optional.empty(), 0, 0);
	}

	public static Works factory(Recipe... recipes) {
		return new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH, List.of(recipes), Optional.empty(), 0, 0);
	}

	public static Works airfield(RunwayPlan runway) {
		return new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH, List.of(), Optional.of(runway), 0, 0);
	}

	public static Works powered(long energyPerDay) {
		return radar(energyPerDay, 0);
	}

	public static Works radar(long energyPerDay, double range) {
		return new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH, List.of(), Optional.empty(), energyPerDay, range);
	}

	public boolean hasAPost() {
		return !post.isEmpty();
	}
}
