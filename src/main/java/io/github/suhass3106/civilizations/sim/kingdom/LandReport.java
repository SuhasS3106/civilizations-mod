package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public record LandReport(Relations.Borders borders, Map<Integer, Pos> flagSpots) implements LandNews {
	public static Supplier<LandReport> of(CivWorldState state, Territory land, long day) {
		Map<Integer, Pos> capitals = new HashMap<>();
		for (Kingdom kingdom : state.kingdoms) {
			Villages.byId(state, kingdom.capitalId)
				.filter(capital -> !kingdom.playerRuled() && KingAi.canPlantFlag(kingdom, capital, day))
				.ifPresent(capital -> capitals.put(kingdom.id, capital.centre));
		}
		List<Pos> places = Flags.places(state);
		int villageId = Kingdoms.freeVillageId(state);
		return () -> calculate(land, capitals, new FlagSpots(land, villageId, places));
	}

	private static LandReport calculate(Territory land, Map<Integer, Pos> capitals, FlagSpots spots) {
		Map<Integer, Pos> best = new HashMap<>();
		capitals.forEach((id, capital) -> spots.best(id, capital).ifPresent(spot -> best.put(id, spot)));
		return new LandReport(land.borders(), Map.copyOf(best));
	}

	@Override
	public Optional<Pos> flagSpot(int kingdomId) {
		return Optional.ofNullable(flagSpots.get(kingdomId));
	}
}
