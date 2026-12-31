package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrainPassengersTest {
	private static final RailSettings SETTINGS = RailSettings.defaults();

	private static Village village(int id, int x, int idle) {
		Village v = new Village(id, "V" + id, new Pos(x, 64, 0), id);
		for (int i = 0; i < idle; i++) {
			Citizen c = new Citizen(v.newId(), "C" + id + "-" + i, false, false);
			c.job = Job.IDLE;
			v.citizens.add(c);
		}
		return v;
	}

	private static void room(Village v, int beds, int jobs) {
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), beds, 0));
		v.jobTargets.put(Job.FARMER, jobs);
	}

	private static TrainState train(int coaches) {
		List<CarKind> cars = new ArrayList<>(List.of(CarKind.LOCOMOTIVE));
		for (int i = 0; i < coaches; i++) {
			cars.add(CarKind.COACH);
		}
		return new TrainState(1, 1, Service.NONE, 1, cars);
	}

	@Test
	void unemployedCitizensBoardWhenTheDestinationHasRoom() {
		Village origin = village(1, 0, 3);
		Village destination = village(2, 100, 0);
		room(destination, 2, 5);
		TrainState train = train(1);
		assertEquals(2, TrainPassengers.board(origin, destination, train, SETTINGS));
		assertEquals(1, origin.citizens.size());
		assertEquals(List.of(1, 2), train.passengers.stream().map(p -> p.citizen().id).toList());
	}

	@Test
	void nobodyBoardsWhenTheDestinationIsFull() {
		Village origin = village(1, 0, 3);
		Village destination = village(2, 100, 0);
		room(destination, 4, 0);
		assertEquals(0, TrainPassengers.board(origin, destination, train(1), SETTINGS));
		assertEquals(3, origin.citizens.size());
	}

	@Test
	void coachSeatsLimitTheBoarding() {
		Village origin = village(1, 0, 20);
		Village destination = village(2, 100, 0);
		room(destination, 50, 50);
		assertEquals(SETTINGS.coachSeats(), TrainPassengers.board(origin, destination, train(1), SETTINGS));
	}

	@Test
	void arrivingCitizenGetsANewIdAndNoHome() {
		Village origin = village(1, 0, 1);
		Village destination = village(2, 100, 0);
		destination.newId();
		destination.newId();
		TrainState train = train(1);
		Citizen rider = origin.citizens.get(0);
		rider.homeBuildingId = 77;
		train.passengers.add(new Passenger(1, rider));
		TrainPassengers.alight(destination, train);
		Citizen arrived = destination.citizens.get(0);
		assertEquals(3, arrived.id);
		assertEquals(rider.name, arrived.name);
		assertNull(arrived.homeBuildingId);
		assertEquals(0, train.passengers.size());
	}
}
