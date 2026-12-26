package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class KingAllErasTest {
	private static final int MOST_DAYS = 4000;
	private static final long DAY = 24_000;
	private static final int TREASURY = 100_000;
	private static final Map<Need, String> ANSWERS = Map.of(Need.KNOWLEDGE, Knowledge.LIBRARY, Need.SOLDIERS,
		Building.ARMY_CAMP, Need.HORSES, Building.STABLE, Need.SIEGE, Building.SIEGE_WORKSHOP);

	private final ResearchScene scene = new ResearchScene();
	private final Kingdom kingdom = scene.learned("Arden");
	private final Village capital = scene.scene.capital(kingdom);

	private void raise(String definitionId) {
		int level = Knowledge.level(scene.state, kingdom, definitionId);
		capital.buildings.removeIf(building -> building.definitionId().equals(definitionId));
		scene.build(kingdom, definitionId, level + 1);
	}

	private void day(int day) {
		KingBuildings.order(scene.state, kingdom, ResearchScene.TREE, day).map(KingOrder.AskFor.class::cast)
			.ifPresent(wish -> raise(ANSWERS.getOrDefault(wish.need(), wish.building())));
		KingResearch.next(scene.state, kingdom, ResearchScene.TREE).ifPresent(topic ->
			assertEquals(Research.Result.STARTED,
				Research.start(scene.state, ResearchScene.TREE, kingdom.id, topic), topic));
		Research.advance(scene.state, ResearchScene.TREE, DAY);
		capital.treasury.deposit(Math.max(0, TREASURY - capital.treasury.balance()));
	}

	@ParameterizedTest
	@EnumSource(Personality.class)
	void kingGoesFromEra1ToEra5AndFinishesEachTopic(Personality personality) {
		kingdom.personality = personality;
		scene.build(kingdom, "civilizations:coal_mine", 1);
		Map<String, Integer> eras = new LinkedHashMap<>();
		int all = ResearchScene.TOPICS.size();
		for (int day = 1; day <= MOST_DAYS && Research.finished(scene.state, kingdom.id).size() < all; day++) {
			day(day);
			eras.putIfAbsent(kingdom.era, day);
		}
		System.out.println(personality + " eras " + eras);
		List<String> open = ResearchScene.TOPICS.stream().map(topic -> topic.id())
			.filter(topic -> !Research.has(scene.state, kingdom, topic)).toList();
		assertEquals(List.of("medieval", "gunpowder", "industrial", "machine", "modern"), List.copyOf(eras.keySet()),
			"open topics " + open);
		assertTrue(open.isEmpty(), "open topics " + open);
	}
}
