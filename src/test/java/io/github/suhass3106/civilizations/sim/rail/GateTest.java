package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GateTest {
	private static RailNode node(int id, CardinalDir outward) {
		return new RailNode(id, new Vec3d(100, 64, 200), outward, 1, 1);
	}

	private static RailEdge line(int id, int from, int to, int fromPlace, int toPlace, int tracks, int side) {
		RailEdge line = new RailEdge(id, EdgeKind.MAIN, from, to,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(100, 64, 0))));
		line.fromPlace = fromPlace;
		line.toPlace = toPlace;
		line.tracks = tracks;
		line.side = side;
		return line;
	}

	@Test
	void theMiddlePlaceIsTheNode() {
		for (CardinalDir outward : CardinalDir.values()) {
			assertEquals(new Vec3d(100, 64, 200), Gate.position(node(1, outward), Gate.MIDDLE));
		}
	}

	@Test
	void placesAreNumberedToTheRight() {
		assertEquals(new Vec3d(100, 64, 204), Gate.position(node(1, CardinalDir.EAST), 1));
		assertEquals(new Vec3d(100, 64, 196), Gate.position(node(1, CardinalDir.WEST), 1));
		assertEquals(new Vec3d(108, 64, 200), Gate.position(node(1, CardinalDir.NORTH), 2));
		assertEquals(new Vec3d(92, 64, 200), Gate.position(node(1, CardinalDir.SOUTH), 2));
	}

	@Test
	void theTracksOfALineMeetTheirPlacesAtTheTwoEnds() {
		RailNode start = new RailNode(1, new Vec3d(0, 64, 0), CardinalDir.EAST, 1, 1);
		RailNode end = new RailNode(2, new Vec3d(500, 64, 0), CardinalDir.WEST, 2, 1);
		RailEdge line = new RailEdge(3, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(Gate.position(start, -2), Gate.position(end, 2))));
		line.fromPlace = -2;
		line.toPlace = 2;
		line.tracks = 5;
		for (int lane = 0; lane < 5; lane++) {
			RailSpline track = line.spline(lane);
			assertEquals(0, Gate.position(start, Gate.placeAt(line, lane, 1)).subtract(track.sampleAt(0)).length(), 1e-6);
			assertEquals(0, Gate.position(end, Gate.placeAt(line, lane, 2)).subtract(track.sampleAt(track.length())).length(),
				1e-6);
		}
	}

	@Test
	void eachPlaceHasACurveToEachPlatform() {
		for (CardinalDir outward : CardinalDir.values()) {
			RailNode node = node(1, outward);
			Vec3d out = outward.vector();
			Vec3d port = node.position().subtract(out.scale(40)).add(out.cross(Vec3d.UP).scale(8));
			RailEdge throat = new RailEdge(3, EdgeKind.THROAT, 1, RailEdge.NONE, StationGeometry.throatSegments(
				new WorldPort(port, outward, 0, false),
				new WorldPort(port.subtract(out.scale(60)), outward.opposite(), 0, false),
				new JunctionSpec(node.position(), outward)));
			for (int place = -Gate.OUTERMOST; place <= Gate.OUTERMOST; place++) {
				RailSpline way = throat.spline(place);
				assertEquals(0, Gate.position(node, place).subtract(way.sampleAt(0)).length(), 1e-6);
				assertEquals(0, throat.spline().sampleAt(throat.length()).subtract(way.sampleAt(way.length())).length(), 1e-6);
				assertEquals(-1, way.tangentAt(0).dot(out), 1e-6);
				assertTrue(StationGeometry.minRadius(way, 0.5) >= 16, outward + " " + place);
			}
		}
	}

	@Test
	void aLineKeepsThePlacesOfAllItsTracks() {
		RailNetwork network = new RailNetwork();
		network.nodes.add(node(1, CardinalDir.EAST));
		assertEquals(List.of(-2, -1, 0, 1, 2), Gate.freePlaces(network, 1));
		network.edges.add(line(9, 1, 2, -2, 2, 2, 1));
		assertEquals(List.of(0, 1, 2), Gate.freePlaces(network, 1));
		assertEquals(List.of(-2, -1, 0), Gate.freePlaces(network, 2));
		network.edges.getFirst().status = EdgeStatus.ABANDONED;
		assertEquals(List.of(-2, -1, 0, 1, 2), Gate.freePlaces(network, 1));
	}

	private static Gate.Places chosen(RailNetwork network, int from, int to) {
		Gate.Places places = Gate.choose(network, from, to).orElseThrow();
		network.edges.add(line(network.newId(), from, to, places.from(), places.to(), 1, places.side()));
		return places;
	}

	@Test
	void aNewLineStartsAtAnOuterPlaceAndLeavesRoomForMoreTracks() {
		RailNetwork network = new RailNetwork();
		assertEquals(new Gate.Places(-2, 2, 1), chosen(network, 1, 2));
		assertEquals(new Gate.Places(2, -2, -1), chosen(network, 1, 3));
		assertEquals(0, chosen(network, 1, 4).from());
	}

	@Test
	void eachLineOfAGateHasItsOwnPlaceUntilTheGateIsFull() {
		RailNetwork network = new RailNetwork();
		Set<Integer> used = new HashSet<>();
		for (int other = 2; other <= 6; other++) {
			assertTrue(used.add(chosen(network, 1, other).from()));
		}
		assertEquals(Optional.empty(), Gate.choose(network, 1, 7));
		network.edges.getFirst().status = EdgeStatus.FAILED;
		assertTrue(Gate.choose(network, 1, 7).isPresent());
	}

	@Test
	void aThroatGetsAndKeepsTheCurvesOfTheLinesThatAreLaid() {
		RailNetwork network = new RailNetwork();
		network.nodes.add(node(1, CardinalDir.EAST));
		RailEdge throat = new RailEdge(3, EdgeKind.THROAT, 1, 1,
			List.of(CubicBezier3D.line(new Vec3d(100, 64, 200), new Vec3d(60, 64, 200))));
		RailEdge line = line(9, 1, 2, -2, 2, 2, 1);
		network.edges.addAll(List.of(throat, line));
		line.status = EdgeStatus.QUOTED;
		assertEquals(List.of(), Gate.layPlaces(network));
		line.status = EdgeStatus.BUILDING;
		assertEquals(List.of(throat), Gate.layPlaces(network));
		assertEquals(List.of(-2, -1, 0), throat.lanes());
		assertEquals(List.of(), Gate.layPlaces(network));
		network.edges.remove(line);
		assertEquals(List.of(), Gate.layPlaces(network));
		assertEquals(3, throat.curves().size());
	}

	@Test
	void twoWaysCrossWhenTheirOrderChanges() {
		RailScene scene = new RailScene();
		int station = scene.station(0, 0, 2);
		RailNode east = scene.gate(station, CardinalDir.EAST);
		RailNode west = scene.gate(station, CardinalDir.WEST);
		assertTrue(mayBothGo(scene, east, -1, 1));
		assertFalse(mayBothGo(scene, east, 1, -1));
		assertFalse(mayBothGo(scene, east, 0, 0));
		assertTrue(mayBothGo(scene, west, 1, -1));
		assertFalse(mayBothGo(scene, west, -1, 1));
	}

	private static boolean mayBothGo(RailScene scene, RailNode gate, int placeOfTrack0, int placeOfTrack1) {
		scene.network.sectionHolder.clear();
		List<RailEdge> tracks = scene.network.edges.stream().filter(edge -> edge.fromNode == gate.id()).toList();
		scene.network.sectionHolder.put(Section.way(tracks.get(0), placeOfTrack0), 5);
		assertTrue(scene.network.mayTake(Section.way(tracks.get(0), placeOfTrack0), 5));
		return scene.network.mayTake(Section.way(tracks.get(1), placeOfTrack1), 6);
	}
}
