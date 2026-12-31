package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.RailPaths.Leg;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.train.Timetable.Stand;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public final class RailTraffic {
	private static final long LONGEST_WAIT = Time.DAY / 2;

	private RailTraffic() {
	}

	public static Optional<RailEdge> track(RailNetwork network, TrainState train) {
		if (train.route.isEmpty()) {
			return network.edge(train.platformEdgeId);
		}
		DirectedEdge last = train.route.getLast();
		if (last.reversed() && train.route.size() >= 2) {
			DirectedEdge before = train.route.get(train.route.size() - 2);
			Optional<RailEdge> near = network.edge(before.edgeId())
				.filter(edge -> edge.kind == EdgeKind.THROAT && !before.reversed());
			if (near.isPresent()) {
				return near;
			}
		}
		return network.edge(last.edgeId());
	}

	public static Optional<Leg> nextLeg(RailNetwork network, TrainState train) {
		return track(network, train).flatMap(near -> network.node(near.fromNode))
			.flatMap(node -> RailPaths.from(network, node, train.service.nextStop()))
			.flatMap(path -> path.legs().stream().findFirst());
	}

	public static boolean hasNoWay(RailNetwork network, TrainState train) {
		return train.phase == TrainPhase.DOCKED && network.villageOf(train.atNode) != train.service.nextStop()
			&& nextLeg(network, train).isEmpty();
	}

	public static Optional<RailEdge> clearance(RailNetwork network, TrainState train, Leg leg) {
		if (comesToward(network, train, leg) || network.isHeldByACraft(leg.edgeId())
			|| network.sectionHolder.containsKey(entry(network, leg)) || letsAnotherGoFirst(network, train, leg)) {
			return Optional.empty();
		}
		return trackAtTheEnd(network, train, leg);
	}

	private static Optional<RailEdge> trackAtTheEnd(RailNetwork network, TrainState train, Leg leg) {
		RailNode end = end(network, leg);
		Optional<RailEdge> track = end.villageId() == train.service.nextStop()
			? RailRules.freePlatform(network, end.id()) : RailRules.freeTrackToPass(network, end.id());
		return track.filter(free -> mayGo(network, train, free));
	}

	private static boolean mayGo(RailNetwork network, TrainState train, RailEdge track) {
		if (Timetable.firstToGo(network, stands(network, null)).filter(first -> first == train.id).isPresent()) {
			return true;
		}
		return !aTrainWaitsTooLong(network)
			&& everyoneArrives(network, train, new Stand(train.id, nextTurn(network), true, track, train.service));
	}

	private static boolean aTrainWaitsTooLong(RailNetwork network) {
		return network.trains.stream().anyMatch(train -> train.phase == TrainPhase.DOCKED
			&& train.phaseTicks > LONGEST_WAIT
			&& nextLeg(network, train).filter(leg -> !network.isHeldByACraft(leg.edgeId())).isPresent());
	}

	public static int nextTurn(RailNetwork network) {
		return 1 + network.trains.stream().mapToInt(train -> train.turn).max().orElse(0);
	}

	public static Section entry(RailNetwork network, Leg leg) {
		List<Section> sections = Section.of(network.edge(leg.edgeId()).orElseThrow(), RailEdge.FIRST_TRACK);
		return leg.reversed() ? sections.getLast() : sections.getFirst();
	}

	private static boolean comesToward(RailNetwork network, TrainState train, Leg leg) {
		DirectedEdge toward = new DirectedEdge(leg.edgeId(), !leg.reversed(), RailEdge.FIRST_TRACK);
		return network.trains.stream().anyMatch(other -> other.id != train.id && other.route.contains(toward));
	}

	private static boolean letsAnotherGoFirst(RailNetwork network, TrainState train, Leg leg) {
		return network.trains.stream()
			.filter(other -> other.id != train.id && other.phase == TrainPhase.DOCKED)
			.filter(other -> train.phase != TrainPhase.DOCKED || other.phaseTicks > train.phaseTicks)
			.anyMatch(other -> nextLeg(network, other)
				.filter(its -> its.edgeId() == leg.edgeId() && its.reversed() != leg.reversed())
				.flatMap(its -> trackAtTheEnd(network, other, its))
				.isPresent());
	}

	public static boolean everyoneArrives(RailNetwork network) {
		return Timetable.everyoneArrives(network, stands(network, null));
	}

	private static boolean everyoneArrives(RailNetwork network, TrainState changed, Stand stand) {
		List<Stand> stands = stands(network, changed);
		stands.add(stand);
		return Timetable.everyoneArrives(network, stands);
	}

	public static boolean hasRoom(RailNetwork network, RailEdge line) {
		return RailRules.tracks(network, line.fromNode).stream().filter(track -> !track.passing).findFirst()
			.filter(track -> everyoneArrives(network, null,
				new Stand(TrainState.NONE, nextTurn(network), true, track, service(network, line))))
			.isPresent();
	}

	public static boolean hasRoom(RailNetwork network, TrainState train, Service service) {
		return track(network, train)
			.filter(track -> everyoneArrives(network, train, stand(train, track, service)))
			.isPresent();
	}

	public static Service service(RailNetwork network, RailEdge line) {
		int from = network.villageOf(line.fromNode);
		return Service.from(from, List.of(from, network.villageOf(line.toNode)));
	}

	private static List<Stand> stands(RailNetwork network, TrainState without) {
		List<Stand> stands = new ArrayList<>();
		for (TrainState train : network.trains) {
			if (train != without) {
				track(network, train).ifPresent(track -> stands.add(stand(train, track, train.service)));
			}
		}
		return stands;
	}

	private static Stand stand(TrainState train, RailEdge track, Service service) {
		boolean heldByItsDriver = train.phase == TrainPhase.DOCKED && train.driverNotch == 0;
		return new Stand(train.id, train.turn, !heldByItsDriver, track, service);
	}

	public static boolean uses(RailNetwork network, TrainState train, int edgeId) {
		return IntStream.range(0, train.service.stops().size())
			.mapToObj(next -> new Service(train.service.stops(), next))
			.flatMap(trip -> RailPaths.find(network, trip.previousStop(), trip.nextStop()).stream())
			.anyMatch(path -> path.legs().stream().anyMatch(leg -> leg.edgeId() == edgeId));
	}

	public static RailNode end(RailNetwork network, Leg leg) {
		return network.edge(leg.edgeId()).map(leg::endNode).flatMap(network::node).orElseThrow();
	}
}
