package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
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

	public static Optional<String> nextInAFarArea(CivWorldState state, Village village) {
		boolean waits = !village.constructionQueue.isEmpty() || !village.autoGrowth;
		if (waits ||!Claims.holdsItsLand(state, village) || !has(village, OUTPOST)) {
			return Optional.empty();
		}
		return Stream.of(BUNKHOUSE, campFor(village.resource))
			.filter(definition -> !has(village, definition))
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

	private static boolean has(Village village, String definition) {
		return village.buildings.stream().anyMatch(b -> b.definitionId().equals(definition));
	}
}
