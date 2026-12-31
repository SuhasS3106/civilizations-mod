package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TrainCargoTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final RailSettings SETTINGS = RailSettings.defaults();
	private static final String LOG = "minecraft:oak_log";

	private static Village village(int id, int citizens, long food) {
		Village v = new Village(id, "V" + id, new Pos(0, 64, 0), id);
		for (int i = 0; i < citizens; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
		v.food = food;
		return v;
	}

	private static TrainState train(int wagons) {
		List<CarKind> cars = new java.util.ArrayList<>(List.of(CarKind.LOCOMOTIVE));
		for (int i = 0; i < wagons; i++) {
			cars.add(CarKind.WAGON);
		}
		return new TrainState(1, 1, Service.NONE, 1, cars);
	}

	@Test
	void foodGoesFromSurplusToNeed() {
		Village origin = village(1, 0, 500);
		Village destination = village(2, 2, 0);
		TrainState train = train(2);
		TrainCargo.load(origin, destination, train, CONFIG, SETTINGS);
		long expected = Math.min(TrainCargo.reserve(destination, CONFIG), 2 * SETTINGS.wagonFood());
		assertEquals(expected, train.food);
		assertEquals(500 - expected, origin.food);
		TrainCargo.unload(destination, train);
		assertEquals(expected, destination.food);
		assertEquals(0, train.food);
	}

	@Test
	void noFoodWhenTheDestinationIsAboveItsReserve() {
		Village destination = village(2, 1, 0);
		destination.food = TrainCargo.reserve(destination, CONFIG) + 10;
		TrainState train = train(1);
		TrainCargo.load(village(1, 0, 500), destination, train, CONFIG, SETTINGS);
		assertEquals(0, train.food);
	}

	@Test
	void ordersLoadOnlyWhatTheOriginHas() {
		Village origin = village(1, 0, 0);
		origin.stockpile.add(LOG, 30);
		TrainState train = train(1);
		train.orders.put(LOG, 100L);
		TrainCargo.load(origin, village(2, 0, 0), train, CONFIG, SETTINGS);
		assertEquals(Map.of(LOG, 30L), train.cargo);
		assertEquals(0, origin.stockpile.total());
	}

	@Test
	void wagonSpaceLimitsTheLoad() {
		Village origin = village(1, 0, 0);
		origin.stockpile = new Stockpile(10000);
		origin.stockpile.add(LOG, 1000);
		TrainState train = train(1);
		train.orders.put(LOG, 1000L);
		TrainCargo.load(origin, village(2, 0, 0), train, CONFIG, SETTINGS);
		assertEquals(SETTINGS.wagonItems(), train.cargo.get(LOG));
	}

	@Test
	void overflowStaysOnTheTrain() {
		Village destination = village(2, 0, 0);
		destination.stockpile = new Stockpile(10);
		TrainState train = train(1);
		train.cargo.put(LOG, 25L);
		TrainCargo.unload(destination, train);
		assertEquals(10, destination.stockpile.total());
		assertEquals(Map.of(LOG, 15L), train.cargo);
	}

	@Test
	void unstaffedWarehouseKeepsStoredGoodsAndBlocksIncomingCargo() {
		Village destination = village(2, 0, 0);
		io.github.suhass3106.civilizations.sim.Building warehouse =
			new io.github.suhass3106.civilizations.sim.Building(
				destination.newId(), io.github.suhass3106.civilizations.sim.Building.WAREHOUSE, 1,
				new Pos(0, 64, 0), 0, java.util.Set.of(), 0, 0);
		destination.buildings.add(warehouse);
		destination.buildingEffects.put(warehouse.id(),
			new io.github.suhass3106.civilizations.sim.construction.Effects(0, 0, 0, 0, false, 512, 1));
		io.github.suhass3106.civilizations.sim.Simulation.applyEffects(destination, CONFIG);
		destination.stockpile.add(LOG, 100);

		TrainState train = train(1);
		train.cargo.put(LOG, 20L);
		TrainCargo.unload(destination, train);

		assertEquals(100, destination.stockpile.total());
		assertEquals(Map.of(LOG, 20L), train.cargo);
	}
}
