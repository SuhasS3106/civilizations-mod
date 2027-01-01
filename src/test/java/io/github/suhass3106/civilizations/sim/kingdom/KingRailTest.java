package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KingRailTest {
	private final CivWorldState state = new CivWorldState();
	private final Kingdom king = new Kingdom(1);
	private final Village capital = place(1);
	private final Village town = place(2);
	private final Village post = place(3);

	KingRailTest() {
		state.kingdoms.add(king);
		king.capitalId = capital.id;
		capital.treasury.deposit(1500);
		post.kind = VillageKind.OUTPOST;
		post.parentId = town.id;
	}

	private Village place(int id) {
		Village place = new Village(id, "Place", new Pos(id * 400, 64, 0), id);
		place.autoGrowth = true;
		state.villages.add(place);
		king.villageIds.add(id);
		state.rail.nodes.add(new RailNode(state.rail.newId(), new Vec3d(place.centre.x(), 64, 0),
			CardinalDir.EAST, id, 1));
		return place;
	}

	private Optional<KingOrder> order(long day) {
		return KingRail.order(state, king, capital, day, KingdomSettings.defaults());
	}

	@Test
	void theParentMustHaveAHallBeforeThePostCanHaveAStation() {
		state.rail.nodes.removeLast();
		assertEquals(new KingOrder.Survey(1, 2), order(1).orElseThrow());
		town.buildings.add(new Building(1, Building.TOWN_HALL, 1, town.centre, 0, Set.of(), 0, 4));
		assertEquals(new KingOrder.AskFor(3, Need.WANTED_BUILDING, Building.TRAIN_STATION), order(1).orElseThrow());
	}

	@Test
	void thePostComesFirstAndTheKingKeepsHisReserve() {
		assertEquals(new KingOrder.Survey(2, 3), order(1).orElseThrow());
		KingOrders.daily(state, 1, SimConfig.defaults(), KingdomSettings.defaults());
		RailEdge line = state.rail.edges.getFirst();
		assertEquals(List.of(line.id), state.rail.surveys);
		assertTrue(order(2).isEmpty());
		line.status = EdgeStatus.QUOTED;
		line.quotes = List.of(new LineQuote(1, 500, 0, 0, 0, 0, Joints.NONE));
		capital.treasury.deposit(1500 - capital.treasury.balance());
		assertEquals(new KingOrder.BuildLine(line.id, 1), order(2).orElseThrow());
		capital.treasury.withdrawUpTo(1);
		assertTrue(order(2).isEmpty());
	}

	@Test
	void tenDaysMustPassAfterPayment() {
		king.lastLineDay = 4;
		assertTrue(order(13).isEmpty());
		assertTrue(order(14).isPresent());
	}
}
