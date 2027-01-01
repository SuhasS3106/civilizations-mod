package io.github.suhass3106.civilizations.sim;

import java.util.Set;

public record Building(
	int id,
	String definitionId,
	int level,
	Pos origin,
	int rotation,
	Set<Pos> footprint,
	int beds,
	int jobSlots,
	String model
) {
	public static final String UNKNOWN_MODEL = "";
	public static final String WHEAT_FIELD = "civilizations:wheat_field";
	public static final String HOUSE = "civilizations:house";
	public static final String TOWN_HALL = "civilizations:town_hall";
	public static final String LARGE_FIELD = "civilizations:large_field";
	public static final String WAREHOUSE = "civilizations:warehouse";
	public static final String TRAIN_STATION = "civilizations:train_station";
	public static final String LOADING_PLATFORM = "civilizations:loading_platform";
	public static final String TOWN_SQUARE = "civilizations:town_square";
	public static final String ARMY_CAMP = "civilizations:army_camp";
	public static final String STABLE = "civilizations:stable";
	public static final String PORTAL_GUARD = "civilizations:portal_guard";
	public static final String PORTAL_BUILDING = "civilizations:portal_building";
	public static final String SIEGE_WORKSHOP = "civilizations:siege_workshop";

	public Building {
		footprint = Set.copyOf(footprint);
	}

	public Building(int id, String definitionId, int level, Pos origin, int rotation, Set<Pos> footprint, int beds,
			int jobSlots) {
		this(id, definitionId, level, origin, rotation, footprint, beds, jobSlots, UNKNOWN_MODEL);
	}

	public Building withPlaces(int newBeds, int newJobSlots) {
		return new Building(id, definitionId, level, origin, rotation, footprint, newBeds, newJobSlots, model);
	}

	public boolean hasKnownModel() {
		return !model.equals(UNKNOWN_MODEL);
	}

	public boolean isField() {
		return definitionId.equals(WHEAT_FIELD) || definitionId.equals(LARGE_FIELD);
	}
}
