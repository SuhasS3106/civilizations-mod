package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;

public final class SeatLocator {
	private SeatLocator() {
	}

	public static Pos seat(CivServer civ, Village village) {
		return village.buildings.stream()
			.filter(b -> !b.legacy() && b.definitionId().equals(Building.TOWN_HALL))
			.findFirst()
			.flatMap(b -> ledger(civ, b))
			.orElse(village.centre);
	}

	private static Optional<Pos> ledger(CivServer civ, Building hall) {
		return civ.definitions().get(hall.definitionId())
			.flatMap(definition -> definition.level(hall.level()))
			.map(LevelDefinition::template)
			.flatMap(id -> civ.templates().get(id, hall.rotation()))
			.flatMap(template -> template.ledger().map(l -> l.offset(hall.origin().x(), hall.origin().y(), hall.origin().z())));
	}
}
