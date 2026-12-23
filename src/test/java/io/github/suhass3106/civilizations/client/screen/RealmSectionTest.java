package io.github.suhass3106.civilizations.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.client.screen.section.RealmSection;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RealmSectionTest {
	@Test
	void movingCitizensChangeOnlyTheMap() {
		assertOnlyMap(new ViewPart.MarkersPart(new Pos(0, 64, 0), 16, List.of(), List.of()));
	}

	@Test
	void territoryAndTerrainChangeOnlyTheMap() {
		assertOnlyMap(new ViewPart.TerritoryPart(0, 0, 0, new byte[0], List.of(), List.of()));
		assertOnlyMap(new ViewPart.MapPart(1, 0, 0, 0, new byte[0]));
		assertOnlyMap(new ViewPart.SightPart(0, 0, 0, new byte[0]));
		assertOnlyMap(new ViewPart.ResourcesPart(Map.of(), 0, 0, List.of(), List.of(), List.of(), List.of()));
	}

	private static void assertOnlyMap(ViewPart part) {
		assertTrue(RealmSection.changesMap(part));
		assertFalse(RealmSection.changesCards(part));
	}
}
