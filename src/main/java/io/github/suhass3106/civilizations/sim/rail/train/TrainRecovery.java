package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class TrainRecovery {
	private TrainRecovery() {
	}

	static void recover(RailNetwork network, TrainState train) {
		List<DirectedEdge> known = train.route.stream()
			.takeWhile(part -> network.edge(part.edgeId()).isPresent()).toList();
		Optional<RouteChain> chain = TrainDispatch.chain(network, known).filter(way -> train.distance <= way.length());
		if (chain.isEmpty()) {
			returnToTrack(network, train);
			return;
		}
		if (stopsAtAnEarlierStation(network, train, known)) {
			return;
		}
		int part = chain.get().partAt(train.distance);
		if (isLine(network, known.get(part))) {
			goBack(network, train, part, chain.get().startOf(part));
		} else {
			returnToTrack(network, train);
		}
	}

	static void turnBack(RailNetwork network, TrainState train) {
		TrainDispatch.chain(network, train.route).ifPresent(chain -> {
			int part = chain.partAt(train.distance);
			if (isLine(network, train.route.get(part))) {
				goBack(network, train, part, chain.startOf(part));
			}
		});
	}

	private static boolean stopsAtAnEarlierStation(RailNetwork network, TrainState train, List<DirectedEdge> known) {
		for (int size = known.size(); size > 0; size--) {
			boolean station = !isLine(network, known.get(size - 1))
				&& (size == known.size() || isLine(network, known.get(size)));
			if (station && reaches(network, train, known.subList(0, size))) {
				shorten(network, train, size);
				return true;
			}
		}
		return false;
	}

	private static boolean reaches(RailNetwork network, TrainState train, List<DirectedEdge> way) {
		return TrainDispatch.chain(network, way)
			.filter(chain -> TrainDispatch.stopDistance(network, train, way, chain) >= train.distance).isPresent();
	}

	private static void shorten(RailNetwork network, TrainState train, int size) {
		List<DirectedEdge> dropped = train.route.subList(size, train.route.size());
		dropped.forEach(part -> network.releaseEdge(part.edgeId(), train.id));
		train.route = new ArrayList<>(train.route.subList(0, size));
	}

	private static void goBack(RailNetwork network, TrainState train, int part, double start) {
		DirectedEdge way = train.route.get(part);
		RailEdge line = network.edge(way.edgeId()).orElseThrow();
		int node = way.reversed() ? line.toNode : line.fromNode;
		Optional<RailEdge> found = trackToGoBack(network, train, node);
		if (found.isEmpty()) {
			train.velocity = 0;
			return;
		}
		RailEdge track = found.get();
		double front = train.distance - start;
		double rear = front - train.length();
		network.releaseAll(train.id);
		RailRules.holdIfAbsent(network, track, train.id);
		train.route = new ArrayList<>(List.of(new DirectedEdge(line.id, !way.reversed(), way.lane())));
		train.route.addAll(TrainDispatch.arrivalParts(network, track, Gate.placeAt(line, way.lane(), node)));
		RouteChain chain = TrainDispatch.chain(network, train.route).orElseThrow();
		train.distance = Math.clamp(line.spline(way.lane()).length() - rear, 0, chain.length());
		train.velocity = 0;
		train.phase = TrainPhase.ACCELERATING;
		TrainSections.holdBody(network, train, chain);
		sendBackTheTrainsBehind(network, way, front);
	}

	private static void sendBackTheTrainsBehind(RailNetwork network, DirectedEdge way, double front) {
		for (TrainState other : network.trains) {
			int part = other.route.indexOf(way);
			Optional<RouteChain> before = part < 0 ? Optional.empty()
				: TrainDispatch.chain(network, other.route.subList(0, part + 1));
			if (before.isEmpty()) {
				continue;
			}
			double start = before.get().startOf(part);
			if (other.distance <= start) {
				returnToTrack(network, other);
			} else if (other.distance - start < front) {
				goBack(network, other, part, start);
			}
		}
	}

	private static Optional<RailEdge> trackToGoBack(RailNetwork network, TrainState train, int node) {
		List<RailEdge> tracks = RailRules.tracks(network, node);
		return tracks.stream().filter(track -> network.isHeldBy(track.id, train.id)).findFirst()
			.or(() -> RailRules.freePlatform(network, node))
			.or(() -> RailRules.freeTrackToPass(network, node))
			.or(() -> tracks.stream().findFirst());
	}

	private static void returnToTrack(RailNetwork network, TrainState train) {
		trackToGoBack(network, train, train.atNode)
			.ifPresentOrElse(track -> TrainDispatch.dock(network, train, track), () -> train.velocity = 0);
	}

	private static boolean isLine(RailNetwork network, DirectedEdge part) {
		return network.edge(part.edgeId()).filter(edge -> edge.kind == EdgeKind.MAIN).isPresent();
	}
}
