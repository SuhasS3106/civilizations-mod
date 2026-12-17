package io.github.suhass3106.civilizations.ui.view;

import java.util.Locale;

public final class BuildingSearch {
	private BuildingSearch() {
	}

	public static boolean matches(ViewPart.BuildingRow building, String name, String query) {
		String wanted = query.trim().toLowerCase(Locale.ROOT);
		if (wanted.isEmpty()) {
			return true;
		}
		String number = wanted.startsWith("#") ? wanted.substring(1) : wanted;
		return name.toLowerCase(Locale.ROOT).contains(wanted)
			|| building.definitionId().toLowerCase(Locale.ROOT).contains(wanted)
			|| String.valueOf(building.id()).equals(number);
	}
}
