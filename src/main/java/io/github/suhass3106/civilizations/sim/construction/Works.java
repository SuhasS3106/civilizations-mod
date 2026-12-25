package io.github.suhass3106.civilizations.sim.construction;

public record Works(long cartridgesPerDay, long shellsPerDay, String post) {
	public static final String NO_POST = "";
	public static final Works NONE = new Works(0, 0, NO_POST);

	public static Works arsenal(long cartridgesPerDay, long shellsPerDay) {
		return new Works(cartridgesPerDay, shellsPerDay, NO_POST);
	}

	public static Works post(String unitId) {
		return new Works(0, 0, unitId);
	}

	public boolean hasAPost() {
		return !post.isEmpty();
	}
}
