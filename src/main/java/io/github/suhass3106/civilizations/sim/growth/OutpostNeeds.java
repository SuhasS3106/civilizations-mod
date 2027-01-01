package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.Optional;
import java.util.stream.Stream;

public final class OutpostNeeds {
	public static final String OUTPOST = "civilizations:outpost";
	public static final String BUNKHOUSE = "civilizations:bunkhouse";
	public static final String LUMBER_CAMP = "civilizations:lumber_camp";
	public static final String MINING_CAMP = "civilizations:mining_camp";
	public static final String COAL_MINE = "civilizations:coal_mine";
	public static final String OIL_WELL = "civilizations:oil_well";

	private OutpostNeeds() {
	}

	public static Optional<String> next(CivWorldState state, Village village) {
		return village.backlog.isEmpty() ? nextInAFarArea(state, village) : Optional.empty();
	}

	public static boolean houseIsDue(CivWorldState state, Village village) {
		return village.stage == StationTowns.Stage.HAMLET && village.growthPoints >= StationTowns.HOUSE_POINTS
			&& village.backlog.isEmpty() && canOrder(state, village) && nextInAFarArea(state, village).isEmpty();
	}

	private static boolean canOrder(CivWorldState state, Village village) {
		return village.constructionQueue.isEmpty() && village.autoGrowth && Claims.holdsItsLand(state, village)
			&& village.hasBuilding(OUTPOST);
	}

	public static Optional<String> nextInAFarArea(CivWorldState state, Village village) {
		if (!canOrder(state, village)) {
			return Optional.empty();
		}
		return Stream.of(BUNKHOUSE, campFor(village.resource))
			.filter(definition -> !village.hasBuilding(definition))
			.findFirst();
	}

	public static boolean isCamp(String definitionId) {
		return Stream.of(Resource.values()).anyMatch(resource -> campFor(resource).equals(definitionId));
	}

	public static String campFor(Resource resource) {
		return switch (resource) {
			case WOOD, RICH_WOOD -> LUMBER_CAMP;
			case ORE -> MINING_CAMP;
			case COAL -> COAL_MINE;
			case OIL -> OIL_WELL;
		};
	}
}
