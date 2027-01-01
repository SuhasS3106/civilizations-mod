package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.RailPaths.Leg;
import io.github.suhass3106.civilizations.sim.rail.RailPaths.Path;
import io.github.suhass3106.civilizations.sim.rail.train.Lookahead;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RailPathsTest {
	private final RailScene scene = new RailScene();
	private final int a = scene.station(0, 0, 2);
	private final int b = scene.station(1000, 0, 2);
	private final int c = scene.station(2000, 0, 2);

	private Path find(int from, int to) {
		return RailPaths.find(scene.network, from, to).orElseThrow();
	}

	@Test
	void aToCGoesThroughB() {
		RailEdge first = scene.line(a, b);
		RailEdge second = scene.line(b, c);
		Path path = find(a, c);
		assertEquals(List.of(new Leg(first.id, false), new Leg(second.id, false)), path.legs());
		assertEquals(first.length() + second.length() + 2 * RailScene.TRACK, path.length(), 1);
		assertEquals(List.of(a, b, c), path.villages(scene.network));
	}

	@Test
	void theWayBackUsesTheLinesInReverse() {
		RailEdge first = scene.line(a, b);
		RailEdge second = scene.line(b, c);
		assertEquals(List.of(new Leg(second.id, true), new Leg(first.id, true)), find(c, a).legs());
	}

	@Test
	void theShorterWayWins() {
		scene.line(a, b);
		scene.line(b, c);
		int far = scene.station(1000, 3000, 1);
		scene.line(a, far);
		scene.line(far, c);
		assertEquals(List.of(a, b, c), find(a, c).villages(scene.network));
	}

	@Test
	void aTurnCostsAsMuchAs320Blocks() {
		RailEdge first = scene.line(a, b);
		RailEdge second = scene.line(b, CardinalDir.WEST, c, CardinalDir.WEST);
		Path path = find(a, c);
		assertEquals(List.of(new Leg(first.id, false), new Leg(second.id, false)), path.legs());
		assertEquals(first.length() + second.length() + RailPaths.TURN, path.length(), 1e-6);
	}

	@Test
	void bothDirectionsStopAtTheFirstGap() {
		RailEdge line = scene.line(a, b);
		line.bridges = List.of(new BridgeSpan(200, 400, CardinalDir.EAST, 0, BridgeStyle.SIMPLE));
		RailSpline track = line.spline();
		assertFalse(RailMaintenance.hit(scene.state, RailEdge.NONE, track.sampleAt(100).add(new Vec3d(0, 10, 0)), 3));
		assertTrue(RailMaintenance.hit(scene.state, RailEdge.NONE, track.sampleAt(100), 3));
		assertTrue(RailMaintenance.hit(scene.state, RailEdge.NONE, track.sampleAt(300), 3));
		assertTrue(RailPaths.find(scene.network, a, b).isEmpty());
		for (boolean reverse : List.of(false, true)) {
			RouteChain chain = new RouteChain(List.of(track), List.of(reverse));
			var route = List.of(new DirectedEdge(line.id, reverse, 0));
			double first = reverse ? track.length() - 300 : 100;
			assertEquals(first - RailMaintenance.GAP_RADIUS, Lookahead.gap(scene.network, route, chain, 0), 0.01);
			assertEquals(first + 200 - RailMaintenance.GAP_RADIUS,
				Lookahead.gap(scene.network, route, chain, first + 1), 0.01);
		}
		assertTrue(RailTrack.of(scene.network).walk(track.sampleAt(90), track.tangentAt(90), 20, 0).isAtTheEnd());
	}

	@Test
	void victoryNeedsBothStationsAndAllTheLand() {
		var state = scene.state;
		var former = Kingdoms.create(state, "West", 1);
		var winner = Kingdoms.create(state, "East", 2);
		var first = state.villages.get(0);
		var last = state.villages.get(1);
		state.villages.forEach(town -> Kingdoms.addVillage(state, former, town));
		RailEdge line = scene.line(a, b);
		ChunkKey middle = new ChunkKey(30, 0);
		line.chunkIndex.add(new ChunkSpan(middle, 410, 426));
		line.chunkIndex.add(new ChunkSpan(new ChunkKey(31, 0), 426, 442));
		assertTrue(RailPaths.reachable(scene.network, a, b));
		Occupation.capture(state, TopicTree.EMPTY, winner, first, 0);
		assertFalse(RailPaths.reachable(scene.network, a, b));
		RailMaintenance.checkLand(state, chunk -> winner.id);
		assertTrue(line.divided);
		Occupation.capture(state, TopicTree.EMPTY, winner, last, 1);
		RailMaintenance.checkLand(state, chunk -> chunk.equals(middle) ? former.id : winner.id);
		assertFalse(RailPaths.reachable(scene.network, a, b));
		assertEquals(List.of(former.id, winner.id), line.landOwners);
		var route = List.of(new DirectedEdge(line.id, false, 0));
		RouteChain chain = new RouteChain(List.of(line.spline()), List.of(false));
		assertEquals(100, Lookahead.gap(scene.network, route, chain, 100));
		RailMaintenance.checkLand(state, chunk -> winner.id);
		assertTrue(RailPaths.reachable(scene.network, a, b));
		assertTrue(winner.villageIds.contains(line.ownerVillageId));
	}

	@Test
	void aBlockedLineIsNoWay() {
		scene.line(a, b).status = EdgeStatus.BLOCKED;
		assertEquals(Optional.empty(), RailPaths.find(scene.network, a, b));
	}

	@Test
	void noWayGivesNothing() {
		scene.line(a, b);
		assertFalse(RailPaths.reachable(scene.network, a, c));
		assertTrue(RailPaths.reachable(scene.network, b, a));
		assertFalse(RailPaths.reachable(scene.network, a, 99));
	}

	@Test
	void aStationWithoutTracksIsNotOnTheWay() {
		int empty = scene.station(1000, 500, 0);
		scene.line(a, empty);
		scene.line(empty, c);
		assertEquals(Optional.empty(), RailPaths.find(scene.network, a, c));
	}

	@Test
	void theResultDoesNotDependOnTheOrderOfTheLines() {
		int north = scene.station(1000, -1000, 1);
		int south = scene.station(1000, 1000, 1);
		scene.line(a, north);
		scene.line(north, c);
		scene.line(a, south);
		scene.line(south, c);
		Path before = find(a, c);
		Collections.reverse(scene.network.edges);
		Collections.reverse(scene.network.nodes);
		assertEquals(before, find(a, c));
	}
}
