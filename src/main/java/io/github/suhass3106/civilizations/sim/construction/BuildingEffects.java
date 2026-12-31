package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import java.util.Optional;
import java.util.function.Function;

public final class BuildingEffects {
	private BuildingEffects() {
	}

	public static boolean refresh(CivWorldState state, Function<String, Optional<BuildingDefinition>> definitions,
			SimConfig config) {
		boolean changed = false;
		for (Village village : state.villages) {
			long storageBefore = storage(village);
			if (refresh(state, village, definitions)) {
				long capacity = village.stockpile.capacity() + storage(village) - storageBefore;
				Simulation.applyEffects(village, config, Math.max(village.stockpile.total(), capacity));
				Homes.assign(village);
				changed = true;
			}
		}
		return changed;
	}

	public static long storage(Village village) {
		return village.buildingEffects.values().stream().mapToLong(Effects::storage).sum();
	}

	private static boolean refresh(CivWorldState state, Village village,
			Function<String, Optional<BuildingDefinition>> definitions) {
		boolean changed = false;
		for (int i = 0; i < village.buildings.size(); i++) {
			Building building = village.buildings.get(i);
			Optional<Effects> effects = definitions.apply(building.definitionId())
				.flatMap(definition -> definition.level(building.level())).map(LevelDefinition::effects);
			if (effects.isPresent()) {
				Building refreshed = building.withPlaces(effects.get().beds(), effects.get().jobSlots());
				village.buildings.set(i, refreshed);
				changed |= !refreshed.equals(building);
				changed |= StructureHealth.replaceEffects(state, village, building.id(), effects.get());
			}
		}
		return changed;
	}
}
