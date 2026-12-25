package io.github.suhass3106.civilizations.sim.economy;

import java.util.List;

public final class Goods {
	public static final String COINS = "civilizations:coins";
	public static final String WOOD = "civilizations:wood";
	public static final String ORE = "civilizations:ore";
	public static final String METAL = "civilizations:metal";
	public static final String POWDER = "civilizations:powder";
	public static final String LIGHT_AMMUNITION = "civilizations:light_ammunition";
	public static final String HEAVY_AMMUNITION = "civilizations:heavy_ammunition";

	private static final List<String> WOOD_SUFFIXES = List.of("_log", "_wood", "_stem", "_hyphae");

	private Goods() {
	}

	public static String fromItem(String itemId) {
		return WOOD_SUFFIXES.stream().anyMatch(itemId::endsWith) ? WOOD : itemId;
	}
}
