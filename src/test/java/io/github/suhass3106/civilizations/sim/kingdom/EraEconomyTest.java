package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EraEconomyTest {
	private static final int DAYS = Integer.parseInt(System.getenv().getOrDefault("CIV_ERA_DAYS", "200"));
	private static final Map<String, Integer> LATEST_DAY = Map.of("gunpowder", 60, "industrial", 180, "machine", 500);

	@ParameterizedTest
	@CsvSource({"1,AGGRESSIVE", "2,DEFENSIVE", "3,TRADER"})
	void kingReachesTheErasWithoutGifts(long seed, Personality personality) {
		GrowingWorld world = new GrowingWorld();
		Kingdom kingdom = world.kingdom(0, 0, seed);
		kingdom.personality = personality;
		List<Integer> settlements = List.copyOf(kingdom.villageIds);
		Map<String, Integer> eras = new LinkedHashMap<>();
		for (int day = 1; day <= DAYS; day++) {
			world.day();
			eras.putIfAbsent(kingdom.era, day);
		}
		String result = seed + " " + personality + " " + eras + ", topics "
			+ Research.finished(world.state, kingdom.id).size() + ", crowns " + world.capital(kingdom).treasury.balance();
		System.out.println("Eras " + result);
		LATEST_DAY.forEach((era, latest) -> assertTrue(
			DAYS < latest || eras.getOrDefault(era, Integer.MAX_VALUE) <= latest, era + " is late: " + result));
		settlements.forEach(id -> assertFalse(
			Villages.byId(world.state, id).orElseThrow().citizens.isEmpty(), "empty settlement " + id));
	}
}
