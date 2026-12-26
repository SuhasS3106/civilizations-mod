package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EraEconomyTest {
	private static final int DAYS = Integer.getInteger("civilizations.eraDays", 300);

	@ParameterizedTest
	@CsvSource({"1,AGGRESSIVE", "2,DEFENSIVE", "3,TRADER"})
	void kingReachesTheGunpowderEraWithoutGifts(long seed, Personality personality) {
		GrowingWorld world = new GrowingWorld();
		Kingdom kingdom = world.kingdom(0, 0, seed);
		kingdom.personality = personality;
		Map<String, Integer> eras = new LinkedHashMap<>();
		for (int day = 1; day <= DAYS; day++) {
			world.day();
			eras.putIfAbsent(kingdom.era, day);
			if (day % 20 == 0) {
				System.out.println("TRACE " + seed + " " + day + " " + describe(world, kingdom));
			}
		}
		System.out.println("ERAS" + seed + " " + personality + " " + eras);
		assertTrue(eras.containsKey("gunpowder"), "" + eras);
	}

	private static String describe(GrowingWorld world, Kingdom kingdom) {
		Village capital = world.capital(kingdom);
		return "topics=" + Research.finished(world.state, kingdom.id).size() + " active="
			+ Research.of(world.state, kingdom.id).map(r -> r.active).orElse("") + " c=" + capital.treasury.balance()
			+ " cap=" + capital.stockpile.capacity() + " " + capital.stockpile.counts() + " need=" + capital.need + " "
			+ capital.wantedBuilding + " q=" + capital.constructionQueue.size() + " people=" + capital.citizens.size()
			+ " builders=" + capital.citizens.stream().filter(c -> c.job == Job.BUILDER).count() + " approval="
			+ Math.round(capital.approval.value()) + " " + capital.buildings.stream()
				.filter(b -> !b.definitionId().contains("house") && !b.definitionId().contains("field"))
				.map(b -> b.definitionId().replace("civilizations:", "") + b.level()).sorted().toList()
			+ " refused=" + world.refused;
	}
}
