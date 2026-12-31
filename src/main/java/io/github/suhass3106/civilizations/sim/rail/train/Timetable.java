package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailEdge;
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

	record Stand(int trainId, int turn, boolean canStart, RailEdge track, Service service) {
	}

	private record Tracks(int villageId, int buildingId, boolean passing) {
		private static Tracks of(RailNode node, boolean passing) {
			return new Tracks(node.villageId(), node.stationBuildingId(), passing);
		}
	}

	private record Trip(int fromNode, int toVillage) {
	}

	private record Place(int trainId, Tracks tracks, int nextStop) {
	}

	private static final class Runner {
		private final Stand start;
		private RailNode node;
		private boolean passing;
		private Service service;
		private int arrivals;

		private Runner(Stand start, RailNode node) {
			this.start = start;
			this.service = start.service;
			standAt(node, start.track.passing);
		}

		private void standAt(RailNode next, boolean onPassingTrack) {
			node = next;
			passing = onPassingTrack;
			if (node.villageId() == service.nextStop()) {
				service = service.advance();
				arrivals++;
			}
		}

		private Tracks tracks() {
			return Tracks.of(node, passing);
		}

		private Place place() {
			return new Place(start.trainId, tracks(), service.next());
		}
	}

	private static final Comparator<Runner> TURNS =
		Comparator.comparingInt((Runner runner) -> runner.start.turn).thenComparingInt(runner -> runner.start.trainId);

	private final RailNetwork network;
	private final List<Runner> waiting = new ArrayList<>();
	private final Map<Tracks, Integer> free = new HashMap<>();
	private final Map<Trip, Optional<RailNode>> trips = new HashMap<>();

	private Timetable(RailNetwork network, List<Stand> stands) {
		this.network = network;
		stands.forEach(stand -> network.node(stand.track.fromNode).map(node -> new Runner(stand, node))
			.ifPresent(this::add));
		waiting.sort(TURNS);
	}

	private void add(Runner runner) {
		change(runner, -1);
		if (nextStation(runner).isPresent()) {
			waiting.add(runner);
		}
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
		return nextStation(runner)
			.filter(node -> isFree(node, false) || node.villageId() != runner.service.nextStop() && isFree(node, true))
			.isPresent();
	}

	private void go(Runner runner) {
		RailNode next = nextStation(runner).orElseThrow();
		change(runner, 1);
		runner.standAt(next, next.villageId() != runner.service.nextStop() && isFree(next, true));
		change(runner, -1);
		waiting.remove(runner);
		waiting.add(runner);
	}

	private Optional<RailNode> nextStation(Runner runner) {
		return trips.computeIfAbsent(new Trip(runner.node.id(), runner.service.nextStop()), trip ->
			RailPaths.from(network, runner.node, trip.toVillage)
				.flatMap(path -> path.legs().stream().findFirst())
				.map(leg -> RailTraffic.end(network, leg)));
	}

	private boolean isFree(RailNode node, boolean passing) {
		return freeTracks(node, passing) > 0;
	}

	private int freeTracks(RailNode node, boolean passing) {
		return free.computeIfAbsent(Tracks.of(node, passing), tracks -> (int) RailRules.tracks(network, node.id())
			.stream().filter(track -> track.passing == passing).count());
	}

	private void change(Runner runner, int tracks) {
		free.put(runner.tracks(), freeTracks(runner.node, runner.passing) + tracks);
	}
}
