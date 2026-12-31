package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class Timetable {
	private static final int MOST_MOVES = 2000;

	record Stand(int trainId, int turn, boolean canStart, RailNode node, Service service) {
	}

	private record Station(int villageId, int buildingId) {
		private static Station of(RailNode node) {
			return new Station(node.villageId(), node.stationBuildingId());
		}
	}

	private record Trip(int fromNode, int toVillage) {
	}

	private record Place(int trainId, Station station, int nextStop) {
	}

	private static final class Runner {
		private final Stand start;
		private RailNode node;
		private Service service;
		private int arrivals;

		private Runner(Stand start) {
			this.start = start;
			this.node = start.node;
			this.service = start.service;
			countArrival();
		}

		private void moveTo(RailNode next) {
			node = next;
			countArrival();
		}

		private void countArrival() {
			if (node.villageId() == service.nextStop()) {
				service = service.advance();
				arrivals++;
			}
		}

		private Place place() {
			return new Place(start.trainId, Station.of(node), service.next());
		}
	}

	private static final Comparator<Stand> TURNS = Comparator.comparingInt(Stand::turn).thenComparingInt(Stand::trainId);

	private final RailNetwork network;
	private final List<Runner> waiting;
	private final Map<Station, Integer> free = new HashMap<>();
	private final Map<Trip, Optional<RailNode>> trips = new HashMap<>();

	private Timetable(RailNetwork network, List<Stand> stands) {
		this.network = network;
		stands.forEach(stand -> change(stand.node, -1));
		this.waiting = new ArrayList<>(stands.stream().sorted(TURNS).map(Runner::new)
			.filter(runner -> nextStation(runner).isPresent()).toList());
	}

	static boolean everyoneArrives(RailNetwork network, List<Stand> stands) {
		return new Timetable(network, stands).everyoneArrives();
	}

	static Optional<Integer> firstToGo(RailNetwork network, List<Stand> stands) {
		Timetable timetable = new Timetable(network, stands);
		return timetable.waiting.stream().filter(runner -> runner.start.canStart).filter(timetable::canGo).findFirst()
			.map(runner -> runner.start.trainId);
	}

	private boolean everyoneArrives() {
		Map<List<Place>, Map<Integer, Integer>> known = new HashMap<>();
		for (int move = 0; move < MOST_MOVES; move++) {
			Map<Integer, Integer> before = known.putIfAbsent(waiting.stream().map(Runner::place).toList(), arrivals());
			if (before != null) {
				return waiting.stream().allMatch(runner -> runner.arrivals > before.get(runner.start.trainId));
			}
			Optional<Runner> next = waiting.stream().filter(this::canGo).findFirst();
			if (next.isEmpty()) {
				return waiting.isEmpty();
			}
			go(next.get());
		}
		return waiting.stream().allMatch(runner -> runner.arrivals > 1);
	}

	private Map<Integer, Integer> arrivals() {
		Map<Integer, Integer> arrivals = new HashMap<>();
		waiting.forEach(runner -> arrivals.put(runner.start.trainId, runner.arrivals));
		return arrivals;
	}

	private boolean canGo(Runner runner) {
		return nextStation(runner).filter(node -> freeTracks(node) > 0).isPresent();
	}

	private void go(Runner runner) {
		RailNode next = nextStation(runner).orElseThrow();
		change(runner.node, 1);
		change(next, -1);
		runner.moveTo(next);
		waiting.remove(runner);
		waiting.add(runner);
	}

	private Optional<RailNode> nextStation(Runner runner) {
		return trips.computeIfAbsent(new Trip(runner.node.id(), runner.service.nextStop()), trip ->
			RailPaths.from(network, runner.node, trip.toVillage)
				.flatMap(path -> path.legs().stream().findFirst())
				.map(leg -> RailTraffic.end(network, leg)));
	}

	private int freeTracks(RailNode node) {
		return free.computeIfAbsent(Station.of(node), station -> RailRules.platforms(network, node.id()));
	}

	private void change(RailNode node, int tracks) {
		free.put(Station.of(node), freeTracks(node) + tracks);
	}
}
