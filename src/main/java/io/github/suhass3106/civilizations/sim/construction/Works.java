package io.github.suhass3106.civilizations.sim.construction;

public record Works(long cartridgesPerDay, long shellsPerDay, String post, double columnHealth) {
	public static final String NO_POST = "";
	public static final double USUAL_COLUMN_HEALTH = 4;
	public static final Works NONE = new Works(0, 0, NO_POST, USUAL_COLUMN_HEALTH);

	public static Works arsenal(long cartridgesPerDay, long shellsPerDay) {
		return new Works(cartridgesPerDay, shellsPerDay, NO_POST, USUAL_COLUMN_HEALTH);
	}

	public static Works post(String unitId) {
		return new Works(0, 0, unitId, USUAL_COLUMN_HEALTH);
	}

	public static Works wall(double columnHealth) {
		return new Works(0, 0, NO_POST, columnHealth);
	}

	public boolean hasAPost() {
		return !post.isEmpty();
	}
}
