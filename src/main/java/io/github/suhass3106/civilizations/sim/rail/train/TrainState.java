package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

public final class TrainState {
	public record Troops(int armyId, int soldiers, List<Integer> vehicles, Optional<Service> previous) {
		public Troops {
			vehicles = List.copyOf(vehicles);
		}
	}

	public Optional<Troops> troops = Optional.empty();
	public static final int NONE = -1;

	public static final long NOT_EXPELLED = -1;

	public final int id;
	public int villageId;
	public long homeBy = NOT_EXPELLED;
	public Service service;
	public int atNode;
	public List<DirectedEdge> route = new ArrayList<>();
	public double distance;
	public double velocity;
	public TrainPhase phase = TrainPhase.DOCKED;
	public int phaseTicks;
	public final List<CarKind> cars = new ArrayList<>();
	public final Map<String, Long> cargo = new TreeMap<>();
	public long food;
	public final List<Passenger> passengers = new ArrayList<>();
	public final Map<String, Long> orders = new TreeMap<>();
	public double maxDistance = Double.POSITIVE_INFINITY;
	public int platformEdgeId = NONE;
	public int driverNotch = NONE;
	public int turn;
	public int exitPlace = Gate.MIDDLE;
	public int siding = NONE;
	public long serviceTicks;
	public long waitingTicks;
	public int goodsAt = NONE;
	public long goodsSince;

	public TrainState(int id, int villageId, Service service, int atNode, List<CarKind> cars) {
		this.id = id;
		this.villageId = villageId;
		this.service = service;
		this.atNode = atNode;
		this.cars.addAll(cars);
	}

	public double length() {
		return cars.stream().mapToDouble(CarKind::length).sum();
	}

	public double coachesLength() {
		return length() - cars.get(0).length();
	}

	public double dockOffset() {
		return cars.get(0).length() + coachesLength() / 2;
	}

	public double carCentre(int carIndex) {
		double ahead = cars.subList(0, carIndex).stream().mapToDouble(CarKind::length).sum();
		return distance - ahead - cars.get(carIndex).length() / 2;
	}

	public long count(CarKind kind) {
		return cars.stream().filter(c -> c == kind).count();
	}

	public TrainState copy() {
		TrainState t = new TrainState(id, villageId, service, atNode, cars);
		t.route = new ArrayList<>(route);
		t.troops = troops;
		t.distance = distance;
		t.velocity = velocity;
		t.phase = phase;
		t.phaseTicks = phaseTicks;
		t.cargo.putAll(cargo);
		t.food = food;
		passengers.forEach(p -> t.passengers.add(p.copy()));
		t.orders.putAll(orders);
		t.maxDistance = maxDistance;
		t.platformEdgeId = platformEdgeId;
		t.turn = turn;
		t.exitPlace = exitPlace;
		t.siding = siding;
		t.serviceTicks = serviceTicks;
		t.waitingTicks = waitingTicks;
		t.goodsAt = goodsAt;
		t.goodsSince = goodsSince;
		t.homeBy = homeBy;
		return t;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof TrainState t
			&& troops.equals(t.troops)
			&& id == t.id && villageId == t.villageId && service.equals(t.service) && atNode == t.atNode
			&& route.equals(t.route) && distance == t.distance && velocity == t.velocity && phase == t.phase
			&& phaseTicks == t.phaseTicks && cars.equals(t.cars) && cargo.equals(t.cargo) && food == t.food
			&& passengers.equals(t.passengers) && orders.equals(t.orders) && maxDistance == t.maxDistance
			&& platformEdgeId == t.platformEdgeId && turn == t.turn && exitPlace == t.exitPlace
			&& siding == t.siding && serviceTicks == t.serviceTicks && waitingTicks == t.waitingTicks
			&& goodsAt == t.goodsAt && goodsSince == t.goodsSince && homeBy == t.homeBy;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, villageId, service, atNode, route, distance, velocity, phase, phaseTicks, cars,
			cargo, food, passengers, orders, maxDistance, platformEdgeId, turn, exitPlace, siding, troops, homeBy);
	}
}
