package io.github.suhass3106.civilizations.sim.rail.train;

import static io.github.suhass3106.civilizations.sim.rail.DealScene.SETTINGS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.KingSupply;
import io.github.suhass3106.civilizations.sim.kingdom.KingTrade;
import io.github.suhass3106.civilizations.sim.rail.DealScene;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import org.junit.jupiter.api.Test;

class ForeignTradeTest {
	private static final SimConfig CONFIG = SimConfig.defaults();

	private final DealScene scene = new DealScene();
	private final RailEdge edge = scene.open();
	private final TrainState train = scene.rails.train(scene.own, edge);
	private final Village home = scene.village(scene.own);
	private final Village abroad = scene.village(scene.theirs);

	@Test
	void goodsThatTheKingdomDoesNotNeedAreSoldAbroad() {
		long seller = scene.coins(scene.own);
		long buyer = scene.coins(scene.theirs);
		long surplus = KingSupply.enough(home) + 20;
		home.stockpile.add(Goods.WOOD, surplus);
		long carried = TrainCargo.goodsToLoad(scene.state, home, train, SETTINGS).getOrDefault(Goods.WOOD, 0L);
		assertTrue(carried > 0 && carried <= 20);

		TrainCargo.load(scene.state, home, train, CONFIG, SETTINGS);
		TrainCargo.unload(scene.state, abroad, train, CONFIG);

		long sold = abroad.stockpile.count(Goods.WOOD);
		assertTrue(sold > 0);
		assertEquals(seller + sold * KingTrade.marketPrice(Goods.WOOD), scene.coins(scene.own));
		assertEquals(buyer - sold * KingTrade.marketPrice(Goods.WOOD), scene.coins(scene.theirs));
	}

	@Test
	void aTrainTakesNothingFromAForeignTown() {
		abroad.stockpile.add(Goods.WOOD, KingSupply.enough(abroad) + 20);
		abroad.food = 500;
		train.orders.put(Goods.WOOD, 1L);

		assertFalse(TrainCargo.waiting(scene.state, abroad, train, SETTINGS));
		assertEquals(0, TrainCargo.load(scene.state, abroad, train, CONFIG, SETTINGS));
	}

	@Test
	void aVisitorPaysTheFareAndComesHome() {
		long before = scene.coins(scene.own);
		TrainState coaches = new TrainState(99, scene.own, train.service, train.atNode,
			java.util.List.of(CarKind.LOCOMOTIVE, CarKind.COACH));
		Citizen idle = new Citizen(home.newId(), "Ash", false, false);
		idle.job = Job.IDLE;
		home.citizens.add(idle);

		TrainPassengers.boardAt(scene.state, home, abroad, coaches, SETTINGS);
		TrainPassengers.arrive(scene.state, abroad, coaches, SETTINGS);

		assertEquals(1, scene.state.rail.visitors.size());
		assertEquals(before + SETTINGS.deals().visitorFare(), scene.coins(scene.own));

		scene.state.rail.trains.add(coaches);
		TrainPassengers.boardAt(scene.state, abroad, home, coaches, SETTINGS);
		TrainPassengers.arrive(scene.state, home, coaches, SETTINGS);

		assertTrue(scene.state.rail.visitors.isEmpty());
		assertEquals(1, home.citizens.size());
	}
}
