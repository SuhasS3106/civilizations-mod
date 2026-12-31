package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.RailPaths.Leg;
import io.github.suhass3106.civilizations.sim.rail.RailPaths.Path;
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
		assertEquals(List.of(new Leg(first.id, false, false), new Leg(second.id, false, false)), path.legs());
		assertEquals(first.length() + second.length() + 2 * RailScene.TRACK, path.length(), 1);
		assertEquals(List.of(a, b, c), path.villages(scene.network));
	}

	@Test
	void theWayBackUsesTheLinesInReverse() {
		RailEdge first = scene.line(a, b);
		RailEdge second = scene.line(b, c);
		assertEquals(List.of(new Leg(second.id, true, false), new Leg(first.id, true, false)), find(c, a).legs());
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
		assertEquals(List.of(new Leg(first.id, false, false), new Leg(second.id, false, true)), path.legs());
		assertEquals(first.length() + second.length() + RailPaths.TURN, path.length(), 1e-6);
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
