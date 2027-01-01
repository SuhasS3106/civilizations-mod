package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Map;
import java.util.Optional;

public interface LandNews {
	LandNews NONE = new LandReport(Relations.Borders.none(), Map.of());

	Relations.Borders borders();

	Optional<Pos> flagSpot(int kingdomId);

	default Map<Integer, Pos> foreignSites(int kingdomId) {
		return Map.of();
	}
}
