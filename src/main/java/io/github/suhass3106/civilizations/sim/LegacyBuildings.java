package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LegacyBuildings {
	public record LegacyPiece(String definitionId, Pos origin, Set<Pos> footprint, Effects effects) {
	}

	private LegacyBuildings() {
	}

	public static void register(Village village, List<LegacyPiece> pieces) {
		for (LegacyPiece piece : pieces) {
			if (village.buildings.stream().anyMatch(b -> overlaps(b.footprint(), piece.footprint()))) {
				continue;
			}
			Building building = new Building(village.newId(), piece.definitionId(), 1, piece.origin(), 0,
				piece.footprint(), true, piece.effects().beds(), piece.effects().jobSlots());
			village.buildings.add(building);
			village.buildingEffects.put(building.id(), piece.effects());
		}
	}

	private static boolean overlaps(Set<Pos> a, Set<Pos> b) {
		Set<Pos> columns = new HashSet<>();
		a.forEach(p -> columns.add(new Pos(p.x(), 0, p.z())));
		return b.stream().anyMatch(p -> columns.contains(new Pos(p.x(), 0, p.z())));
	}
}
