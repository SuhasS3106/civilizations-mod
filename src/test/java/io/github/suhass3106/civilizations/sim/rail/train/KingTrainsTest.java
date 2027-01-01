package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.KingOrders;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KingTrainsTest {
	private final CivWorldState state = TrainFixtures.state(2, 2);
	private final RailEdge line = TrainFixtures.main(state);
	private final Village post = state.villages.getLast();

	KingTrainsTest() {
		Kingdom king = new Kingdom(1);
		king.capitalId = TrainFixtures.A;
		king.villageIds.addAll(List.of(TrainFixtures.A, TrainFixtures.B));
		state.kingdoms.add(king);
		for (Village place : state.villages) {
			place.stockpile = new Stockpile(10000);
			place.buildings.add(new Building(place == post ? TrainFixtures.STATION_B : TrainFixtures.STATION_A,
				Building.TRAIN_STATION, 3, place.centre, 0, Set.of(), 0, 4));
		}
		post.kind = VillageKind.OUTPOST;
		post.parentId = king.capitalId;
		day(1);
	}

	private void day(int day) {
		KingOrders.daily(state, day, SimConfig.defaults(), KingdomSettings.defaults());
	}

	@Test
	void theSecondTrainNeedsThreeFullDaysOfGoods() {
		assertEquals(1, state.rail.trains.size());
		post.stockpile.add(Goods.COAL, 100);
		day(2);
		post.stockpile.remove(Goods.COAL, 100);
		day(3);
		post.stockpile.add(Goods.COAL, 100);
		day(4);
		day(5);
		day(6);
		assertEquals(1, state.rail.trains.size());
		day(7);
		assertEquals(2, state.rail.trains.size());
		day(8);
		assertEquals(2, state.rail.trains.size());
	}

	@Test
	void moreThanOneQuarterOfTheTimeStartsASurveyThenWork() {
		TrainState train = state.rail.trains.getFirst();
		train.serviceTicks = 100;
		train.waitingTicks = 25;
		day(2);
		assertTrue(state.rail.surveys.isEmpty());
		train.waitingTicks++;
		day(3);
		assertEquals(List.of(line.id), state.rail.surveys);
		line.quotes = List.of(new LineQuote(2, 100, 0, 0, 0, 0, Joints.NONE));
		day(4);
		assertEquals(4, state.kingdoms.getFirst().lastLineDay);
		assertEquals(0, train.waitingTicks);
	}
}
