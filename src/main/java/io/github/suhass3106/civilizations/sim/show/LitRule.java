package io.github.suhass3106.civilizations.sim.show;

import java.util.Optional;
import java.util.Set;

public final class LitRule {
	private static final Set<String> FIRES = Set.of("minecraft:campfire", "minecraft:soul_campfire", "minecraft:furnace",
		"minecraft:blast_furnace", "minecraft:smoker");
	private static final String LAMP = "minecraft:redstone_lamp";
	private static final Set<String> LAMPS_THAT_SHOW_WORK = Set.of("radar_station", "laboratory", "electronics_factory",
		"power_station", "missile_site");
	private static final String LOFT_DOOR = "minecraft:spruce_trapdoor";
	private static final String STABLE = "stable";
	private static final Set<String> FIRES_IN_AN_ALARM = Set.of("army_camp", "field_camp");
	private static final String WATCH_FIRE = "outpost";

	private LitRule() {
	}

	public static boolean follows(String building, String blockId) {
		return FIRES.contains(blockId) || LAMP.equals(blockId) && LAMPS_THAT_SHOW_WORK.contains(building)
			|| opens(building, blockId);
	}

	private static boolean opens(String building, String blockId) {
		return STABLE.equals(building) && LOFT_DOOR.equals(blockId);
	}

	public static Optional<Boolean> wanted(String building, String blockId, BuildingShow show) {
		if (!follows(building, blockId)) {
			return Optional.empty();
		}
		return Optional.of(!show.isStopped() && (show.works() || building.equals(WATCH_FIRE)
			|| show.activity() == Activity.ALARM && FIRES_IN_AN_ALARM.contains(building)));
	}
}
