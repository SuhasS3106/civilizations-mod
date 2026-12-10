package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.LegacyBuildings.LegacyPiece;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LegacyBuildingsTest {
	private static LegacyPiece piece(String definition, int x, int beds) {
		return new LegacyPiece(definition, new Pos(x, 64, 0), Set.of(new Pos(x, 64, 0), new Pos(x + 1, 64, 0)),
			new Effects(beds, 0, 0, 0, false, 0));
	}

	@Test
	void registersInOrderAndSkipsOverlaps() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		LegacyBuildings.register(v, List.of(piece(Building.HOUSE, 10, 2), piece(Building.HOUSE, 11, 3), piece(Building.WHEAT_FIELD, 20, 0)));
		assertEquals(2, v.buildings.size());
		Building first = v.buildings.get(0);
		assertEquals(Building.HOUSE, first.definitionId());
		assertTrue(first.legacy());
		assertEquals(2, first.beds());
		assertEquals(1, first.level());
		assertEquals(Building.WHEAT_FIELD, v.buildings.get(1).definitionId());
		assertEquals(Set.of(first.id(), v.buildings.get(1).id()), v.buildingEffects.keySet());
		assertEquals(new Effects(2, 0, 0, 0, false, 0), v.buildingEffects.get(first.id()));
	}
}
