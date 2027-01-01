package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.WorldPort;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;

public final class StationPorts {
	private StationPorts() {
	}

	public static boolean isStation(CivServer civ, Building building) {
		return civ.definitions().get(building.definitionId()).filter(BuildingDefinition::isStation).isPresent();
	}

	public static List<WorldPort> gate(CivServer civ, BuildingDefinition definition, int rotation, Pos origin) {
		return civ.templates().get(definition.levels().getLast().template(), rotation)
			.map(template -> StationGeometry.worldPorts(template.trackPorts(), origin)).orElse(List.of());
	}

	public static List<WorldPort> ports(CivServer civ, Building building, int level) {
		return civ.definitions().get(building.definitionId())
			.flatMap(definition -> definition.level(level))
			.map(LevelDefinition::template)
			.flatMap(id -> civ.templates().get(id, building.rotation()))
			.map(template -> StationGeometry.worldPorts(template.trackPorts(), building.origin()))
			.orElse(List.of());
	}
}
