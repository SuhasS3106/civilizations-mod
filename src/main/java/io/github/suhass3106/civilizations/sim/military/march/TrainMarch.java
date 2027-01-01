package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.march.March.Ride;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Lookahead;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.sim.rail.train.RailTraffic;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState.Troops;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TrainMarch {
	private TrainMarch() {
	}

	private static boolean owns(CivWorldState state, Army army, int town) {
		return Kingdoms.of(state, town).filter(owner -> owner.id == army.kingdomId).isPresent();
	}

	private static Optional<RailPaths.Path> path(CivWorldState state, Army army, int from, int to) {
		return RailPaths.find(state.rail, from, to).filter(route -> !route.legs().isEmpty())
			.filter(route -> route.legs().stream().allMatch(leg ->
				mayRide(state, army, state.rail.edge(leg.edgeId()).orElseThrow())));
	}

	private static boolean mayRide(CivWorldState state, Army army, RailEdge line) {
		return state.rail.dealOn(line.id).isPresent() ? RailDeals.carriesSoldiers(state, line, army.kingdomId)
			: owns(state, army, line.ownerVillageId) && owns(state, army, state.rail.villageOf(line.fromNode))
				&& owns(state, army, state.rail.villageOf(line.toNode));
	}

	public static Optional<March> planTroopTrain(CivWorldState state, Army army, Vec3d from, Vec3d goal,
			RailSettings settings, Optional<March> alternative) {
		double walking = Marches.WALKING_SPEED * MarchCosts.OPEN;
		double best = alternative.map(march -> march.time() / Marches.WALKING_SPEED)
			.orElse(from.horizontalDistance(goal) / walking);
		Optional<March> choice = alternative;
		for (Village start : state.villages) {
			if (!Stations.has(start, Stop.ARMY) || start.distanceTo(from) > Math.max(64, start.buildRadius)
					|| !owns(state, army, start.id)) {
				continue;
			}
			for (Village end : state.villages) {
				if (end == start || !Stations.has(end, Stop.ARMY) || !RailDeals.mayStop(state, start.id, end.id)) {
					continue;
				}
				var route = path(state, army, start.id, end.id);
				if (route.isEmpty()) {
					continue;
				}
				int node = startNode(state.rail, route.get());
				var platform = RailRules.tracks(state.rail, node).stream().filter(track -> !track.passing).findFirst();
				if (platform.isEmpty()) {
					continue;
				}
				Vec3d at = platform.get().spline().sampleAt(platform.get().length());
				double time = (from.horizontalDistance(at) + end.distanceTo(goal)) / walking
					+ route.get().length() / settings.maxSpeed() + settings.dwellTicks() + 2 * settings.bellTicks();
				if (time < best) {
					best = time;
					choice = Optional.of(new March(from, List.of(new March.Leg(at, MarchCosts.OPEN)), 0,
						Optional.of(new Ride(start.id, end.id, goal, 0, 0))));
				}
			}
		}
		return choice;
	}

	private static int startNode(RailNetwork network, RailPaths.Path route) {
		var first = route.legs().getFirst();
		return first.startNode(network.edge(first.edgeId()).orElseThrow());
	}

	public static void step(CivWorldState state, RailSettings settings) {
		for (TrainState train : List.copyOf(state.rail.trains)) {
			train.troops.ifPresent(load -> {
				var army = Armies.byId(state, load.armyId()).filter(a -> a.march != null && a.march.atPlatform());
				if (army.isEmpty()) {
					release(state, train, load, position(state.rail, train));
				} else {
					travel(state, army.get(), train, load);
				}
			});
		}
		for (Army army : state.military.armies) {
			if (army.march != null && army.march.atPlatform() && state.rail.trains.stream()
					.noneMatch(train -> train.troops.filter(load -> load.armyId() == army.id).isPresent())) {
				board(state, army, army.march.ride().orElseThrow(), settings);
			}
		}
	}

	private static void board(CivWorldState state, Army army, Ride ride, RailSettings settings) {
		RailNetwork network = state.rail;
		var route = path(state, army, ride.from(), ride.to());
		if (route.isEmpty()) {
			walk(army, army.march.end(), ride);
			return;
		}
		int soldiers = Armies.soldiers(army).size() - ride.delivered();
		List<Craft> vehicles = state.military.crafts.stream().filter(army::has).skip(ride.vehicles()).toList();
		int node = startNode(network, route.get());
		double longest = route.get().legs().stream().mapToDouble(leg ->
			TrainDispatch.longestTrain(network, network.edge(leg.edgeId()).orElseThrow())).min().orElseThrow();
		Service service = Service.from(ride.from(), List.of(ride.from(), ride.to()));
		Optional<TrainState> free = network.trains.stream().filter(train -> train.phase == TrainPhase.DOCKED
			&& network.villageOf(train.atNode) == ride.from() && owns(state, army, train.villageId)
			&& train.troops.isEmpty() && train.driverNotch == TrainState.NONE && train.passengers.isEmpty()
			&& train.food == 0 && train.cargo.isEmpty() && train.orders.isEmpty() && train.length() <= longest
			&& (soldiers > 0 && train.count(CarKind.COACH) > 0 || !vehicles.isEmpty() && train.count(CarKind.WAGON) > 0)
			&& RailTraffic.hasRoom(network, train, service)).findFirst();
		TrainState train;
		if (free.isPresent()) {
			train = free.get();
		} else {
			List<CarKind> cars = new ArrayList<>(List.of(CarKind.LOCOMOTIVE));
			double room = longest - CarKind.LOCOMOTIVE.length();
			int coaches = Math.ceilDiv(soldiers, settings.coachSeats());
			int wagons = Math.ceilDiv(vehicles.size(), settings.vehiclesPerWagon());
			while (cars.size() <= settings.troopCars() && (coaches > 0 || wagons > 0)) {
				CarKind car = coaches > 0 ? CarKind.COACH : CarKind.WAGON;
				if (car.length() > room) {
					break;
				}
				cars.add(car);
				room -= car.length();
				if (car == CarKind.COACH) {
					coaches--;
				} else {
					wagons--;
				}
			}
			if (cars.size() == 1) {
				walk(army, army.march.end(), ride);
				return;
			}
			var platform = RailRules.freePlatform(network, node);
			if (platform.isEmpty()) {
				walk(army, army.march.end(), ride);
				return;
			}
			train = new TrainState(network.newId(), ride.from(), service, node, cars);
			train.platformEdgeId = platform.get().id;
			if (!RailTraffic.hasRoom(network, train, service)) {
				walk(army, army.march.end(), ride);
				return;
			}
			train.turn = RailTraffic.nextTurn(network);
			RailRules.hold(network, platform.get(), train.id);
			network.trains.add(train);
		}
		int seats = (int) train.count(CarKind.COACH) * settings.coachSeats();
		List<Integer> aboard = vehicles.stream().limit(train.count(CarKind.WAGON) * settings.vehiclesPerWagon())
			.map(craft -> craft.id).toList();
		train.troops = Optional.of(new Troops(army.id, Math.min(seats, soldiers), aboard, free.map(t -> t.service)));
		train.service = service;
		train.phaseTicks = settings.dwellTicks();
		aboard.forEach(id -> Crew.craft(state, id).ifPresent(craft -> craft.stowed = true));
	}

	private static Vec3d position(RailNetwork network, TrainState train) {
		return TrainDispatch.chain(network, train.route).map(chain -> chain.sampleAt(train.distance))
			.orElseGet(() -> network.edge(train.platformEdgeId).map(edge -> edge.spline().sampleAt(edge.length()))
				.orElse(Vec3d.ZERO));
	}

	private static void travel(CivWorldState state, Army army, TrainState train, Troops load) {
		Ride ride = army.march.ride().orElseThrow();
		Vec3d at = position(state.rail, train);
		List<Soldier> soldiers = Armies.soldiers(army);
		soldiers.stream().skip(ride.delivered()).limit(load.soldiers()).forEach(soldier -> soldier.position = at);
		boolean arrived = train.phase == TrainPhase.DOCKED && state.rail.villageOf(train.atNode) == ride.to();
		boolean blocked = train.route.isEmpty() ? RailTraffic.hasNoWay(state.rail, train)
			: TrainDispatch.chain(state.rail, train.route)
				.map(chain -> Lookahead.gap(state.rail, train.route, chain, train.distance) <= train.distance)
				.orElse(true);
		if (!arrived && !blocked && owns(state, army, ride.from()) && RailDeals.mayStop(state, ride.from(), ride.to())) {
			return;
		}
		release(state, train, load, at);
		int delivered = ride.delivered() + load.soldiers();
		int vehicles = ride.vehicles() + load.vehicles().size();
		if (arrived && (delivered < soldiers.size() || vehicles < state.military.crafts.stream().filter(army::has).count())) {
			army.march = new March(army.march.start(), army.march.legs(), army.march.done(),
				Optional.of(new Ride(ride.from(), ride.to(), ride.goal(), delivered, vehicles)));
		} else {
			walk(army, at, ride);
		}
	}

	private static void walk(Army army, Vec3d at, Ride ride) {
		army.march = March.straight(at, ride.goal(), MarchCosts.OPEN);
	}

	private static void release(CivWorldState state, TrainState train, Troops load, Vec3d at) {
		for (int id : load.vehicles()) {
			Crew.craft(state, id).ifPresent(craft -> {
				craft.stowed = false;
				craft.motion = CraftMotion.at(at, craft.motion.yaw());
			});
		}
		train.troops = Optional.empty();
		if (load.previous().isEmpty()) {
			state.rail.releaseAll(train.id);
			state.rail.trains.remove(train);
		} else {
			Service previous = load.previous().get();
			train.service = train.phase == TrainPhase.DOCKED && state.rail.villageOf(train.atNode) == previous.nextStop()
				? previous.advance() : previous;
		}
	}

	public static void hit(CivWorldState state, TrainState train, double lostShare) {
		if (lostShare <= 0) {
			return;
		}
		train.troops.ifPresent(load -> Armies.byId(state, load.armyId()).ifPresent(army -> {
			if (army.march == null || army.march.ride().isEmpty()) {
				return;
			}
			int lost = Math.clamp((int) Math.ceil(load.soldiers() * lostShare), 0, load.soldiers());
			Armies.soldiers(army).stream().skip(army.march.ride().get().delivered()).limit(lost)
				.forEach(soldier -> Losses.die(state, soldier));
			army.squads.forEach(squad -> Losses.settle(squad, false, 1));
			train.troops = Optional.of(new Troops(army.id, load.soldiers() - lost, load.vehicles(), load.previous()));
		}));
	}
}
