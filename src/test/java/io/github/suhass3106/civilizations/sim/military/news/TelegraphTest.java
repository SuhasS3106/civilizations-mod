package io.github.suhass3106.civilizations.sim.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TelegraphTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final int STEP = 20;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Kingdom brenn = scene.kingdom("Brenn", 10);
	private final Village capital = scene.capital(arden);
	private final Village middle = scene.village(arden, 10);
	private final Village town = scene.village(arden, 10);

	TelegraphTest() {
		arden.rulers.add(new PlayerRef(new UUID(0, 1)));
	}

	private void office(Village village) {
		village.buildings.add(new Building(state.military.newId(), Telegraph.OFFICE, 1, new Pos(0, 64, 0), 0,
			Set.of(new Pos(0, 64, 0)), 0, 1));
	}

	private Link road(Village from, Village to) {
		Link link = new Link(from.id, to.id, LinkKind.ROAD, LinkState.WORKING, 1000);
		state.links.add(link);
		return link;
	}

	private void send() {
		Messages.send(state, CATALOG, arden.id, 0, NewsRoute.middle(town), "battle_won", List.of("Brenn"), 0);
		Messages.advance(state, CATALOG, player -> Optional.empty(), STEP, STEP);
	}

	@Test
	void messageArrivesAtOnceOnAWire() {
		office(capital);
		office(town);
		road(town, capital);
		send();
		assertEquals(1, arden.pendingNotices.size());
	}

	@Test
	void roadWithoutOfficesNeedsAMessenger() {
		road(town, capital);
		send();
		assertTrue(arden.pendingNotices.isEmpty());
	}

	@Test
	void threeOfficesMakeOneNetwork() {
		List.of(capital, middle, town).forEach(this::office);
		road(town, middle);
		road(capital, middle);
		assertTrue(Telegraph.connected(state, town.id, capital.id));
	}

	@Test
	void cutWireSendsAMessenger() {
		office(capital);
		office(town);
		Link link = road(town, capital);
		link.state = LinkState.BROKEN;
		assertTrue(Telegraph.lines(state, arden).getFirst().cut());
		send();
		assertTrue(arden.pendingNotices.isEmpty());
		link.state = LinkState.WORKING;
		assertTrue(Telegraph.connected(state, town.id, capital.id));
	}

	@Test
	void roadShowsTheStateOfItsWire() {
		Link link = road(town, capital);
		assertEquals(Telegraph.Wire.NONE, Telegraph.wire(state, link));
		office(capital);
		office(town);
		assertEquals(Telegraph.Wire.WORKING, Telegraph.wire(state, link));
		link.state = LinkState.BROKEN;
		assertEquals(Telegraph.Wire.CUT, Telegraph.wire(state, link));
		link.state = LinkState.NO_ROUTE;
		assertEquals(Telegraph.Wire.NONE, Telegraph.wire(state, link));
	}

	@Test
	void wireDoesNotCrossEnemyLand() {
		Village enemy = scene.capital(brenn);
		List.of(capital, enemy, town).forEach(this::office);
		road(town, enemy);
		road(enemy, capital);
		assertFalse(Telegraph.connected(state, town.id, capital.id));
	}
}
