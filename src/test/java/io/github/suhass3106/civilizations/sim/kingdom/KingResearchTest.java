package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class KingResearchTest {
	private final ResearchScene scene = new ResearchScene();

	private Kingdom king(Personality personality) {
		Kingdom kingdom = scene.learned("Arden");
		kingdom.personality = personality;
		return kingdom;
	}

	private Optional<String> next(Kingdom kingdom) {
		return KingResearch.next(scene.state, kingdom, ResearchScene.TREE);
	}

	private void day(long day) {
		KingOrders.daily(scene.state, day, SimConfig.defaults(), KingdomSettings.defaults(), ResearchScene.TREE,
			LandNews.NONE);
	}

	@Test
	void aggressiveKingStartsWithSoldiers() {
		assertEquals(Optional.of("spearmen"), next(king(Personality.AGGRESSIVE)));
	}

	@Test
	void defensiveKingStartsWithDefences() {
		Kingdom kingdom = king(Personality.DEFENSIVE);
		scene.finishMedieval(kingdom);
		scene.research(kingdom).finished.add("powder");
		kingdom.era = "gunpowder";
		scene.build(kingdom, "civilizations:university", 1);
		assertEquals(Optional.of("cannon"), next(kingdom));
		scene.research(kingdom).finished.add("cannon");
		assertEquals(Optional.of("star_forts"), next(kingdom));
	}

	@Test
	void kingKeepsAReserveOf200Crowns() {
		Kingdom kingdom = king(Personality.AGGRESSIVE);
		Village capital = scene.scene.capital(kingdom);
		capital.treasury.withdrawUpTo(Long.MAX_VALUE);
		capital.treasury.deposit(299);
		assertEquals(Optional.empty(), next(kingdom));
		capital.treasury.deposit(1);
		assertEquals(Optional.of("spearmen"), next(kingdom));
	}

	@Test
	void kingBuildsALibraryBeforeResearch() {
		Kingdom kingdom = scene.kingdom("Arden");
		day(1);
		assertEquals(Need.KNOWLEDGE, scene.scene.capital(kingdom).need);
		assertTrue(Research.of(scene.state, kingdom.id).isEmpty());
	}

	@ParameterizedTest
	@EnumSource(Personality.class)
	void eachPersonalityCanFinishTheMedievalEra(Personality personality) {
		Kingdom kingdom = king(personality);
		scene.keyBuildings(kingdom);
		for (int day = 1; day <= 40 && kingdom.era.equals("medieval"); day++) {
			day(day);
			Research.advance(scene.state, ResearchScene.TREE, 24_000);
		}
		assertEquals("gunpowder", kingdom.era);
	}
}
