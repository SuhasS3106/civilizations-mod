package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record BuildingDefinition(String id, String category, List<LevelDefinition> levels, int buffer,
		Optional<Waterside> waterside, boolean servesSoldiers) {
	public static final String CAMP = "camp";
	public static final double WORKS_STRENGTH = 1.5;
	private static final String MILITARY = "military";
	private static final Set<String> STRONGER = Set.of(CAMP, "industry", "transport", MILITARY);

	public record Waterside(int waterLine, int depth, int reach) {
	}

	public BuildingDefinition {
		levels = List.copyOf(levels);
	}

	public BuildingDefinition(String id, String category, List<LevelDefinition> levels, int buffer) {
		this(id, category, levels, buffer, Optional.empty(), false);
	}

	public boolean canStandIn(VillageKind kind) {
		return kind != VillageKind.COMPLEX || servesSoldiers || category.equals(MILITARY);
	}

	public int reach(Village village) {
		return Math.max(village.buildRadius, waterside.map(Waterside::reach).orElse(0));
	}

	public int reach(Village village, SimConfig config) {
		return isStation() && Stations.needsRoom(village) ? Math.max(reach(village), config.outpostStationRadius())
			: reach(village);
	}

	public boolean isCamp() {
		return category.equals(CAMP);
	}

	public boolean isStation() {
		return !levels.getFirst().effects().stops().isEmpty();
	}

	public double strength(int level) {
		return level(level).flatMap(LevelDefinition::strength).orElse(STRONGER.contains(category) ? WORKS_STRENGTH : 1);
	}

	public BuildingDefinition withTopics(Set<String> finished) {
		return new BuildingDefinition(id, category, levels.stream().map(level -> level.withTopics(finished)).toList(), buffer,
			waterside, servesSoldiers);
	}

	public Optional<LevelDefinition> level(int number) {
		if (number < 1 || number > levels.size()) {
			return Optional.empty();
		}
		return Optional.of(levels.get(number - 1));
	}
}
