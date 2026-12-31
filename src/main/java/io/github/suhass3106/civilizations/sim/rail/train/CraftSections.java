package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork.Curve;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class CraftSections {
	private static final double TOUCH = 1.5;
	private static final double STEP = 4;
	private static final double SIGNAL_MARGIN = 8;
	private static final double SEEN_WHILE_STANDING = 16;
	private static final double BUFFER = 1;

	public record Place(Vec3d middle, Vec3d ahead, double length, double speed, double wayToStop) {
		private Vec3d end(double side) {
			return middle.add(ahead.scale(side * length / 2));
		}
	}

	public record Red(boolean ahead, boolean behind) {
		public static final Red NONE = new Red(false, false);
	}

	private record Entry(Curve curve, Section section, double along, Vec3d way) {
	}

	private CraftSections() {
	}

	public static int key(int craftId) {
		return TrainState.NONE - 1 - craftId;
	}

	public static Red update(RailNetwork network, int craftId, Place place) {
		int key = key(craftId);
		List<Curve> curves = network.openCurves();
		Set<Section> kept = below(network, curves, place);
		kept.forEach(section -> network.sectionHolder.putIfAbsent(section, key));
		Red red = new Red(look(network, curves, key, place, 1, kept), look(network, curves, key, place, -1, kept));
		network.sectionHolder.entrySet().removeIf(held -> held.getValue() == key && !kept.contains(held.getKey()));
		return red;
	}

	public static void retain(RailNetwork network, Set<Integer> craftIds) {
		Set<Integer> keys = craftIds.stream().map(CraftSections::key).collect(Collectors.toSet());
		network.sectionHolder.values().removeIf(holder -> holder < TrainState.NONE && !keys.contains(holder));
	}

	public static double limit(RailNetwork network, TrainState train, List<Place> places) {
		return Optional.of(train.route).filter(route -> !places.isEmpty())
			.flatMap(route -> TrainDispatch.chain(network, route)).map(chain -> places.stream().mapToDouble(place -> inFront(network, train, chain, place)).min()
				.orElse(Double.POSITIVE_INFINITY))
			.orElse(Double.POSITIVE_INFINITY);
	}

	private static double inFront(RailNetwork network, TrainState train, RouteChain chain, Place place) {
		double nearest = Double.POSITIVE_INFINITY;
		for (int part = 0; part < train.route.size(); part++) {
			DirectedEdge way = train.route.get(part);
			RailSpline track = network.edge(way.edgeId()).orElseThrow().spline(way.lane());
			if (touches(track, place.middle)) {
				double along = track.distanceNear(place.middle);
				double middle = chain.startOf(part) + (chain.reversed(part) ? track.length() - along : along);
				if (middle > train.distance) {
					nearest = Math.min(nearest, Math.max(train.distance, middle - place.length / 2 - BUFFER));
				}
			}
		}
		return nearest;
	}

	private static Set<Section> below(RailNetwork network, List<Curve> curves, Place place) {
		Set<Section> sections = new HashSet<>();
		for (double from = -place.length / 2; from < place.length / 2 + STEP; from += STEP) {
			double at = Math.min(from, place.length / 2);
			entries(network, curves, place.middle.add(place.ahead.scale(at)), place.ahead)
				.forEach(entry -> sections.add(entry.section));
		}
		return sections;
	}

	private static boolean look(RailNetwork network, List<Curve> curves, int key, Place place, int side,
			Set<Section> kept) {
		boolean moves = place.speed * side > 0;
		double reach = moves ? place.wayToStop + SIGNAL_MARGIN : SEEN_WHILE_STANDING;
		RailTrack rails = RailTrack.of(network);
		Vec3d way = place.ahead.scale(side);
		Optional<RailTrack.Spot> start = rails.nearest(place.end(side), TOUCH);
		if (start.isEmpty()) {
			return false;
		}
		Vec3d at = start.get().place();
		for (double gone = 0; gone < reach; gone += STEP) {
			RailTrack.Walk walk = rails.walk(at, way, STEP, 0);
			at = walk.place();
			way = walk.way();
			for (Entry entry : entries(network, curves, at, way)) {
				if (kept.contains(entry.section)) {
					continue;
				}
				if (!isFree(network, key, entry)) {
					return true;
				}
				if (moves) {
					network.sectionHolder.put(entry.section, key);
					kept.add(entry.section);
				}
			}
			if (walk.isAtTheEnd()) {
				return false;
			}
		}
		return false;
	}

	private static boolean isFree(RailNetwork network, int key, Entry entry) {
		Vec3d alongTheEdge = entry.curve.spline().tangentAt(entry.along);
		DirectedEdge toward =
			new DirectedEdge(entry.curve.edge().id, alongTheEdge.dot(entry.way) > 0, entry.curve.lane());
		return network.mayTake(entry.section, key) && network.trains.stream().noneMatch(train -> train.route.contains(toward));
	}

	private static List<Entry> entries(RailNetwork network, List<Curve> curves, Vec3d at, Vec3d way) {
		return curves.stream().filter(curve -> touches(curve.spline(), at))
			.flatMap(curve -> entries(network, curve, at, way)).toList();
	}

	private static Stream<Entry> entries(RailNetwork network, Curve curve, Vec3d at, Vec3d way) {
		double along = curve.spline().distanceNear(at);
		int edgeId = curve.edge().id;
		Stream<Section> crossings = network.crossingsOn(edgeId).stream()
			.filter(crossing -> crossing.range(edgeId, curve.lane()).filter(range -> range.contains(along)).isPresent())
			.map(FlatCrossing::section);
		return Stream.concat(Stream.of(Section.at(curve.edge(), curve.lane(), along)), crossings)
			.map(section -> new Entry(curve, section, along, way));
	}

	private static boolean touches(RailSpline track, Vec3d at) {
		return new RailTrack(List.of(track.segments())).nearest(at, TOUCH).isPresent();
	}
}
