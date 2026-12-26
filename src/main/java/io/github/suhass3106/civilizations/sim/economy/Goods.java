package io.github.suhass3106.civilizations.sim.economy;

import java.util.List;
import java.util.Set;

public final class Goods {
	public static final String COINS = "civilizations:coins";
	public static final String WOOD = "civilizations:wood";
	public static final String ORE = "civilizations:ore";
	public static final String METAL = "civilizations:metal";
	public static final String POWDER = "civilizations:powder";
	public static final String COAL = "civilizations:coal";
	public static final String OIL = "civilizations:oil";
	public static final String STEEL = "civilizations:steel";
	public static final String FUEL = "civilizations:fuel";
	public static final String ELECTRONICS = "civilizations:electronics";
	public static final String WOOL = "civilizations:wool";
	public static final String FABRIC = "civilizations:fabric";
	public static final String WATER = "civilizations:water";
	public static final String LIGHT_AMMUNITION = "civilizations:light_ammunition";
	public static final String HEAVY_AMMUNITION = "civilizations:heavy_ammunition";

	public static final String ENERGY = "civilizations:energy";

	private static final String OWN = "civilizations:";
	private static final Set<String> KNOWN = Set.of(WOOD, ORE, METAL, POWDER, COAL, OIL, STEEL, FUEL, LIGHT_AMMUNITION,
		HEAVY_AMMUNITION, ENERGY, ELECTRONICS, WOOL, FABRIC, WATER);
	private static final List<String> WOOD_SUFFIXES = List.of("_log", "_wood", "_stem", "_hyphae");

	private Goods() {
	}

	public static boolean isKnown(String good) {
		return !good.startsWith(OWN) || KNOWN.contains(good);
	}

	public static String fromItem(String itemId) {
		if (itemId.endsWith("_wool")) {
			return WOOL;
		}
		return WOOD_SUFFIXES.stream().anyMatch(itemId::endsWith) ? WOOD : itemId;
	}
}
