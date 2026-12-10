package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TemplateTest {
	@Test
	void atTranslatesEverything() {
		Template template = new Template(
			"civilizations:test/level_1",
			Map.of(new Pos(1, 0, 2), "minecraft:stone"),
			Set.of(new Pos(0, 0, 0), new Pos(1, 0, 0)),
			new Pos(3, 1, 0),
			Optional.of(new Pos(2, 1, 2)));
		PlacedTemplate placed = template.at(new Pos(10, 64, 20));
		assertEquals(Map.of(new Pos(11, 64, 22), "minecraft:stone"), placed.blocks());
		assertEquals(new Pos(13, 65, 20), placed.entrance());
		assertEquals(Optional.of(new Pos(12, 65, 22)), placed.ledger());
		assertEquals(Set.of(new Pos(10, 64, 20), new Pos(11, 64, 20)), placed.footprint());
	}
}
