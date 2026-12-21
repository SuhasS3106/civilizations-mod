package io.github.suhass3106.civilizations.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.suhass3106.civilizations.client.screen.RoyalScreen.Section;
import java.util.List;
import org.junit.jupiter.api.Test;

class RoyalActionTest {
	@Test
	void realmOffersEveryShortcut() {
		assertEquals(List.of(RoyalAction.ORDER_BUILDING, RoyalAction.DEPOSIT, RoyalAction.CLOSE),
			RoyalAction.forSection(Section.REALM));
	}

	@Test
	void buildTabDoesNotOfferOrderBuilding() {
		assertEquals(List.of(RoyalAction.CLOSE), RoyalAction.forSection(Section.BUILD));
	}

	@Test
	void treasuryTabDoesNotOfferDeposit() {
		assertEquals(List.of(RoyalAction.CLOSE), RoyalAction.forSection(Section.TREASURY));
	}

	@Test
	void tabsAboutPeopleAndGoodsOfferOrderBuilding() {
		for (Section section : List.of(Section.CITIZENS, Section.APPROVAL, Section.RESOURCES)) {
			assertEquals(List.of(RoyalAction.ORDER_BUILDING, RoyalAction.CLOSE), RoyalAction.forSection(section));
		}
	}

	@Test
	void everyTabEndsWithClose() {
		for (Section section : Section.values()) {
			List<RoyalAction> actions = RoyalAction.forSection(section);
			assertEquals(RoyalAction.CLOSE, actions.getLast());
			assertFalse(actions.isEmpty());
		}
	}
}
