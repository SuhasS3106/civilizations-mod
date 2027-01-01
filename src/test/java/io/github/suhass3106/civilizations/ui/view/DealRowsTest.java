package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.DealScene;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DealRowsTest {
	private final DealScene scene = new DealScene();

	private List<ViewPart.DealVerb> verbs(int village) {
		return DealRows.of(scene.state, village).getFirst().buttons().stream().map(ViewPart.DealButton::verb).toList();
	}

	@Test
	void aForeignStationCanTakeAProposal() {
		assertEquals(List.of(scene.theirs), DealRows.abroad(scene.state, scene.own).stream().map(v -> v.id).toList());

		scene.war();

		assertEquals(List.<Village>of(), DealRows.abroad(scene.state, scene.own));
	}

	@Test
	void thePartnerCanAnswerAProposalAfterTheRouteIsKnown() {
		RailDeal deal = scene.propose();
		assertTrue(DealRows.of(scene.state, scene.theirs).isEmpty());

		scene.route(deal, Set.of());

		assertTrue(verbs(scene.theirs).contains(ViewPart.DealVerb.ACCEPT));
		assertTrue(!verbs(scene.own).contains(ViewPart.DealVerb.ACCEPT));
	}
}
