package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TrainCargoTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final RailSettings SETTINGS = RailSettings.defaults();
	private static final String LOG = "minecraft:oak_log";

	private final CivWorldState state = new CivWorldState();

	private Village village(int id, int citizens, long food) {
		Village v = new Village(id, "V" + id, new Pos(0, 64, 0), id);
		for (int i = 0; i < citizens; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
		v.food = food;
		state.villages.add(v);
		return v;
	}

	private Village camp(int id, int citizens, String good, long amount) {
		Village camp = village(id, citizens, 0);
		camp.kind = VillageKind.OUTPOST;
		camp.stockpile.add(good, amount);
		return camp;
	}

	private static TrainState train(int wagons, Integer... stops) {
		List<CarKind> cars = new ArrayList<>(List.of(CarKind.LOCOMOTIVE));
		for (int i = 0; i < wagons; i++) {
			cars.add(CarKind.WAGON);
		}
		return new TrainState(1, 1, new Service(List.of(stops), 1), 1, cars);
	}

	private void load(Village origin, TrainState train) {
		TrainCargo.load(state, origin, train, CONFIG, SETTINGS);
	}

	private void unload(Village stop, TrainState train) {
		TrainCargo.unload(state, stop, train, CONFIG);
	}

	@Test
	void foodGoesFromSurplusToNeed() {
		Village origin = village(1, 0, 500);
		Village destination = village(2, 2, 0);
		TrainState train = train(2, 1, 2);
		load(origin, train);
		long expected = Math.min(TrainCargo.reserve(destination, CONFIG), 2 * SETTINGS.wagonFood());
		assertEquals(expected, train.food);
		assertEquals(500 - expected, origin.food);
		unload(destination, train);
		assertEquals(expected, destination.food);
		assertEquals(0, train.food);
	}

	@Test
	void noFoodWhenTheDestinationIsAboveItsReserve() {
		Village destination = village(2, 1, 0);
		destination.food = TrainCargo.reserve(destination, CONFIG) + 10;
		TrainState train = train(1, 1, 2);
		load(village(1, 0, 500), train);
		assertEquals(0, train.food);
	}

	@Test
	void ordersLoadOnlyWhatTheOriginHas() {
		Village origin = village(1, 0, 0);
		village(2, 0, 0);
		origin.stockpile.add(LOG, 30);
		TrainState train = train(1, 1, 2);
		train.orders.put(LOG, 100L);
		load(origin, train);
		assertEquals(Map.of(LOG, 30L), train.cargo);
		assertEquals(0, origin.stockpile.total());
	}

	@Test
	void wagonSpaceLimitsTheLoad() {
		Village origin = village(1, 0, 0);
		village(2, 0, 0);
		origin.stockpile = new Stockpile(10000);
		origin.stockpile.add(LOG, 1000);
		TrainState train = train(1, 1, 2);
		train.orders.put(LOG, 1000L);
		load(origin, train);
		assertEquals(SETTINGS.wagonItems(), train.cargo.get(LOG));
	}

	@Test
	void overflowStaysOnTheTrain() {
		Village destination = village(2, 0, 0);
		destination.stockpile = new Stockpile(10);
		TrainState train = train(1, 1, 2);
		train.cargo.put(LOG, 25L);
		unload(destination, train);
		assertEquals(10, destination.stockpile.total());
		assertEquals(Map.of(LOG, 15L), train.cargo);
	}

	@Test
	void unstaffedWarehouseKeepsStoredGoodsAndBlocksIncomingCargo() {
		Village destination = village(2, 0, 0);
		Building warehouse = new Building(destination.newId(), Building.WAREHOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		destination.buildings.add(warehouse);
		destination.buildingEffects.put(warehouse.id(), new Effects(0, 0, 0, 0, false, 512, 1));
		Simulation.applyEffects(destination, CONFIG);
		destination.stockpile.add(LOG, 100);

		TrainState train = train(1, 1, 2);
		train.cargo.put(LOG, 20L);
		unload(destination, train);

		assertEquals(100, destination.stockpile.total());
		assertEquals(Map.of(LOG, 20L), train.cargo);
	}

	@Test
	void ordersComeFirstAndCampGoodsFillTheRest() {
		Village camp = camp(1, 0, Goods.COAL, 100);
		village(2, 0, 0).stockpile = new Stockpile(10_000);
		camp.stockpile = new Stockpile(10_000);
		camp.stockpile.add(Goods.COAL, 1000);
		camp.stockpile.add(Goods.WATER, 1000);
		camp.stockpile.add(LOG, 1000);
		TrainState train = train(1, 1, 2);
		train.orders.put(LOG, 100L);
		load(camp, train);
		assertEquals(Map.of(LOG, 100L, Goods.COAL, SETTINGS.wagonItems() - 100), train.cargo);
		assertEquals(SETTINGS.wagonItems(), camp.goodsMovedThisWeek);
	}

	@Test
	void aTownGivesNothingWithoutAnOrder() {
		Village town = village(1, 0, 0);
		village(2, 0, 0);
		town.stockpile.add(Goods.COAL, 100);
		TrainState train = train(1, 1, 2);
		load(town, train);
		assertEquals(Map.of(), train.cargo);
	}

	@Test
	void goodsPassACampOnTheWayToTheTown() {
		Village mine = camp(1, 1, Goods.COAL, 60);
		Village forest = camp(2, 1, Goods.WOOD, 40);
		Village town = village(3, 0, 5000);
		TrainState train = train(2, 1, 2, 3);
		load(mine, train);
		unload(forest, train);
		load(forest, train);
		assertEquals(Map.of(Goods.COAL, 60L, Goods.WOOD, 40L), train.cargo);
		unload(town, train);
		assertEquals(Map.of(), train.cargo);
		assertEquals(60, town.stockpile.count(Goods.COAL));

		load(town, train);
		unload(mine, train);
		unload(forest, train);
		assertEquals(TrainCargo.reserve(mine, CONFIG), mine.food);
		assertEquals(TrainCargo.reserve(forest, CONFIG), forest.food);
		assertEquals(0, train.food);
	}

	@Test
	void aFullTownGetsOnlyWhatItHasRoomFor() {
		Village mine = camp(1, 0, Goods.COAL, 200);
		Village town = village(2, 0, 0);
		town.stockpile = new Stockpile(50);
		town.stockpile.add(LOG, 20);
		TrainState train = train(1, 1, 2);
		load(mine, train);
		assertEquals(Map.of(Goods.COAL, 30L), train.cargo);
		load(mine, train);
		assertEquals(Map.of(Goods.COAL, 30L), train.cargo);
	}

	@Test
	void theTownOfAComputerKingTakesAsMuchAsByRoad() {
		Village mine = camp(1, 0, Goods.COAL, 200);
		Village town = village(2, 0, 0);
		Kingdom kingdom = new Kingdom(1);
		kingdom.villageIds.addAll(List.of(1, 2));
		state.kingdoms.add(kingdom);
		TrainState train = train(1, 1, 2);
		load(mine, train);
		assertEquals(100, train.cargo.get(Goods.COAL));
		kingdom.rulers.add(new PlayerRef(new UUID(1, 2)));
		load(mine, train);
		assertEquals(200, train.cargo.get(Goods.COAL));
		unload(town, train);
		assertEquals(200, town.stockpile.count(Goods.COAL));
	}

	@Test
	void goodsThatNoLaterStopNeedsLeaveTheTrain() {
		Village mine = camp(1, 0, Goods.COAL, 0);
		village(2, 0, 0).kind = VillageKind.OUTPOST;
		TrainState train = train(1, 1, 2);
		train.cargo.put(Goods.COAL, 10L);
		unload(mine, train);
		assertEquals(Map.of(), train.cargo);
	}
}
