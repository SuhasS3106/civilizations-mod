package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import java.util.List;
import org.junit.jupiter.api.Test;

class KingEraTest {
	private static final int YEAR = 365;

	@Test
	void kingReachesTheGunpowderEraInAYear() {
		GrowingWorld world = new GrowingWorld();
		Kingdom kingdom = world.kingdom(0, 0, 11);
		kingdom.personality = Personality.DEFENSIVE;
		int day = 0;
		while (day < YEAR && kingdom.era.equals("medieval")) {
			world.day();
			day++;
		}
		Village capital = world.capital(kingdom);
		System.out.println("Day of the new era: " + day);
		assertEquals("gunpowder", kingdom.era, "topics " + Research.finished(world.state, kingdom.id) + ", buildings "
			+ capital.buildings.stream().map(b -> b.definitionId() + " " + b.level()).sorted().toList() + ", need "
			+ capital.need + " " + capital.wantedBuilding + ", coins " + capital.treasury + ", refused " + world.refused);
	}

	@Test
	void kingWantsAUniversityWhenTheLibraryIsAtItsEnd() {
		ResearchScene scene = new ResearchScene();
		Kingdom kingdom = scene.kingdom("Arden");
		kingdom.era = "industrial";
		scene.build(kingdom, Knowledge.LIBRARY, Knowledge.HIGHEST_LIBRARY);
		List<String> wanted = KingBuildings.wantedBuildings(scene.state, kingdom, scene.scene.capital(kingdom),
			ResearchScene.TREE);
		assertTrue(wanted.contains("civilizations:university"), "" + wanted);
	}
}
