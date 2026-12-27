package io.github.suhass3106.civilizations.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.client.screen.RoyalScreen.Section;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScrollPositionsTest {
	@Test
	void eachSectionKeepsItsOwnPosition() {
		ScrollPositions<Section> positions = new ScrollPositions<>();
		positions.keep(Section.BUILD, List.of(120.0));
		positions.keep(Section.TREASURY, List.of(40.0));
		assertEquals(List.of(120.0), positions.of(Section.BUILD));
		assertEquals(List.of(40.0), positions.of(Section.TREASURY));
		assertEquals(List.of(), positions.of(Section.REALM));
	}
}
