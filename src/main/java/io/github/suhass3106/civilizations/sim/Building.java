package io.github.suhass3106.civilizations.sim;

import java.util.Set;

public record Building(
	int id,
	String definitionId,
	int level,
	Pos origin,
	int rotation,
	Set<Pos> footprint,
	boolean legacy,
	int beds,
	int jobSlots
) {
	public static final String WHEAT_FIELD = "civilizations:wheat_field";
	public static final String HOUSE = "civilizations:house";
	public static final String TOWN_HALL = "civilizations:town_hall";
	public static final String STOREHOUSE = "civilizations:storehouse";

	public Building {
		footprint = Set.copyOf(footprint);
	}
}
