package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

class RailTrafficTest {
	private static final int LONG_ENOUGH = 40_000;

	private final RailScene scene = new RailScene();
	private long tick;

	private void run(BooleanSupplier until) {
		for (int i = 0; i < LONG_ENOUGH && !until.getAsBoolean(); i++) {
			step();
		}
		assertTrue(until.getAsBoolean(), () -> "it did not occur in " + LONG_ENOUGH + " ticks: " + scene.network.trains.stream()
			.map(train -> train.phase + " " + train.distance + " " + train.route + " " + train.service).toList()
			+ scene.network.sectionHolder);
	}

	private void step() {
		Trains.advance(scene.state, tick, tick + 1, SimConfig.defaults(), RailSettings.defaults());
		tick++;
	}

	private int village(TrainState train) {
		return scene.network.villageOf(train.atNode);
	}

	private void stops(TrainState train, Integer... stops) {
		assertEquals(Optional.empty(), TrainDispatch.setStops(scene.network, train, List.of(stops)));
	}

	private boolean moves(TrainState train) {
		return train.velocity > 0;
	}

	@Test
	void aMovingTrainStopsBeforeDamageNearAndFar() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		RailEdge line = scene.line(a, b);
		TrainState train = scene.train(a, line);
		run(() -> moves(train));
		assertTrue(RailMaintenance.hit(scene.state, RailEdge.NONE, line.spline().sampleAt(400), 2));
		var far = scene.state.copy();
		Trains.advance(scene.state, tick, tick + 1200, SimConfig.defaults(), RailSettings.defaults(), true);
		Trains.advance(far, tick, tick + 1200, SimConfig.defaults(), RailSettings.defaults(), false);
		tick += 1200;
		assertEquals(far.rail, scene.network);
		assertEquals(0, train.velocity);
		RouteChain way = TrainDispatch.chain(scene.network, train.route).orElseThrow();
		assertEquals(400 - RailMaintenance.GAP_RADIUS, line.spline().distanceNear(way.sampleAt(train.distance)), 0.1);
		assertEquals(1, RailMaintenance.repairBrokenBeds(scene.state));
		run(() -> train.phase == TrainPhase.DOCKED);
		assertEquals(b, village(train));
	}

	@Test
	void aTrainGoesThroughBWithoutAStop() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		int c = scene.station(2000, 0, 1);
		TrainState train = scene.train(a, scene.line(a, b));
		scene.line(b, c);
		stops(train, a, c);
		run(() -> moves(train));
		run(() -> train.phase == TrainPhase.DOCKED);
		assertEquals(c, village(train));
		assertEquals(a, train.service.nextStop());
	}

	@Test
	void aTrainTakesThePlacesOfItsLineAtTheGates() {
		int a = scene.station(0, 0, 3);
		int b = scene.station(1000, 0, 3);
		int c = scene.station(2000, 0, 3);
		RailEdge first = scene.line(a, -2, b, 2);
		RailEdge second = scene.line(b, -1, c, 1);
		TrainState train = scene.train(a, first);
		stops(train, a, c);
		run(() -> train.route.stream().anyMatch(part -> part.edgeId() == second.id));
		assertEquals(List.of(2, -1, 0, 1, 0), train.route.stream().map(DirectedEdge::lane).toList());
		assertHasNoJump(TrainDispatch.chain(scene.network, train.route).orElseThrow());
		run(() -> village(train) == c && train.phase == TrainPhase.DOCKED);
	}

	@Test
	void trainsWhoseWaysCrossInFrontOfAStationWaitForEachOther() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(1000, 200, 1);
		int c = scene.station(1000, -200, 1);
		TrainState first = scene.train(a, scene.line(a, 2, b, 0));
		TrainState second = scene.train(a, scene.line(a, 0, c, 0));
		int trips = 0;
		for (int i = 0; i < LONG_ENOUGH; i++) {
			int before = village(first);
			step();
			trips += before == village(first) ? 0 : 1;
			if (moves(first) && moves(second)) {
				assertDoNotTouch(first, second);
			}
		}
		assertTrue(trips > 5, "only " + trips + " trips");
	}

	@Test
	void trainsPassEachOtherOnALineWithTwoTracks() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(3000, 0, 2);
		RailEdge line = scene.wideLine(a, b, 2);
		TrainState first = scene.train(a, line);
		run(() -> village(first) == b);
		TrainState second = scene.train(a, line);
		int passes = 0;
		for (int i = 0; i < LONG_ENOUGH; i++) {
			step();
			if (moves(first) && moves(second)) {
				assertDoNotTouch(first, second);
				passes += directions(line).size() > 1 ? 1 : 0;
			}
			assertKeepToTheRight(line);
		}
		assertTrue(passes > 100, "the trains met in " + passes + " ticks");
	}

	private void assertKeepToTheRight(RailEdge line) {
		for (TrainState train : scene.network.trains) {
			for (DirectedEdge part : train.route) {
				if (part.edgeId() == line.id) {
					assertEquals(part.reversed() ? 0 : 1, part.lane(), "tick " + tick + ": " + train.route);
				}
			}
		}
	}

	@Test
	void aTrainTakesTheOtherTrackOnlyWhenItsOwnIsClosed() {
		int a = scene.station(0, 0, 2);
		RailEdge line = scene.wideLine(a, scene.station(3000, 0, 2), 2);
		TrainState train = scene.train(a, line);
		scene.network.sectionHolder.put(Section.of(line, 1).get(5), CraftSections.key(1));
		run(() -> moves(train));
		assertTrue(train.route.contains(new DirectedEdge(line.id, false, 0)), train.route.toString());
	}

	@Test
	void aTrainWaitsForItsOwnTrackWhileAnotherTrainIsAtItsStart() {
		int a = scene.station(0, 0, 2);
		RailEdge line = scene.wideLine(a, scene.station(3000, 0, 2), 2);
		TrainState first = scene.train(a, line);
		TrainState second = scene.train(a, line);
		assertTrue(TrainDispatch.tryDepart(scene.network, first));
		assertFalse(TrainDispatch.tryDepart(scene.network, second));
	}

	@Test
	void theMiddleTrackIsForBothDirections() {
		int a = scene.station(0, 0, 3);
		int b = scene.station(3000, 0, 3);
		RailEdge line = scene.wideLine(a, b, 3);
		TrainState first = scene.train(a, line);
		TrainState second = scene.train(a, line);
		assertTrue(TrainDispatch.tryDepart(scene.network, first));
		TrainDispatch.tryDepart(scene.network, second);
		run(() -> !second.route.isEmpty());
		assertTrue(second.route.contains(new DirectedEdge(line.id, false, 1)), second.route.toString());
	}

	private void assertDoNotTouch(TrainState first, TrainState second) {
		RouteChain one = TrainDispatch.chain(scene.network, first.route).orElseThrow();
		RouteChain two = TrainDispatch.chain(scene.network, second.route).orElseThrow();
		for (double s = first.distance - first.length(); s <= first.distance; s += 2) {
			for (double t = second.distance - second.length(); t <= second.distance; t += 2) {
				double apart = one.sampleAt(s).subtract(two.sampleAt(t)).length();
				assertTrue(apart > 2 * CarKind.HALF_WIDTH, "tick " + tick + ": " + apart + " " + first.route + second.route);
			}
		}
	}

	private static void assertHasNoJump(RouteChain chain) {
		for (double s = 0; s < chain.length(); s += 0.5) {
			double step = chain.sampleAt(s + 0.5).subtract(chain.sampleAt(s)).length();
			assertTrue(step < 0.51, "a jump of " + step + " at " + s);
		}
	}

	private double slowestSpeedInB(boolean centreTrack) {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 3);
		int c = scene.station(2000, 0, 1);
		scene.network.edges.stream().filter(edge -> edge.stationVillageId == b && edge.platformTrack == 1)
			.forEach(edge -> edge.passing = centreTrack);
		TrainState train = scene.train(a, scene.line(a, b));
		RailEdge second = scene.line(b, c);
		stops(train, a, c);
		run(() -> train.route.stream().anyMatch(part -> part.edgeId() == second.id));
		assertEquals(centreTrack, train.route.stream().flatMap(part -> scene.network.edge(part.edgeId()).stream())
			.anyMatch(edge -> edge.passing));
		double slowest = train.velocity;
		while (scene.network.trains.getFirst().route.stream().anyMatch(part ->
			scene.network.edge(part.edgeId()).orElseThrow().stationVillageId == b)) {
			step();
			slowest = Math.min(slowest, train.velocity);
		}
		return slowest;
	}

	@Test
	void levelsOneToThreeArePassedAtSixBlocksEachSecond() {
		assertEquals(6, slowestSpeedInB(false) * 20, 0.01);
	}

	@Test
	void theCentreTrackIsPassedAtFullSpeed() {
		assertEquals(RailSettings.defaults().maxSpeed(), slowestSpeedInB(true), 1e-9);
	}

	@Test
	void aTrainNeverStopsForGoodsOnAPassingTrack() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 2);
		scene.network.edges.stream().filter(edge -> edge.stationVillageId == b && edge.platformTrack == 0)
			.forEach(edge -> edge.passing = true);
		TrainState train = scene.train(a, scene.line(a, b));
		run(() -> village(train) == b);
		assertFalse(scene.network.edge(train.platformEdgeId).orElseThrow().passing);
	}

	@Test
	void twoTrainsFollowEachOther() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(2000, 0, 3);
		RailEdge line = scene.line(a, b);
		TrainState first = scene.train(a, line);
		TrainState second = scene.train(a, line);
		run(() -> moves(first) && moves(second));
		assertTrue(scene.network.isHeldBy(line.id, first.id));
		assertTrue(scene.network.isHeldBy(line.id, second.id));
		run(() -> village(first) == b && village(second) == b);
	}

	@Test
	void trainsNeverMeetOnOneLine() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(1000, 0, 2);
		RailEdge line = scene.line(a, b);
		TrainState first = scene.train(a, line);
		run(() -> village(first) == b);
		TrainState second = scene.train(a, line);
		for (int i = 0; i < LONG_ENOUGH; i++) {
			step();
			assertFalse(directions(line).size() > 1, "two trains come toward each other");
		}
	}

	private List<Boolean> directions(RailEdge line) {
		return scene.network.trains.stream().flatMap(train -> train.route.stream())
			.filter(part -> part.edgeId() == line.id).map(part -> part.reversed()).distinct().toList();
	}

	@Test
	void aTrainWaitsForAFreeTrack() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		int c = scene.station(2000, 0, 2);
		TrainState first = scene.train(a, scene.line(a, b));
		TrainState second = scene.train(b, scene.line(b, c));
		stops(first, a, c);
		for (int i = 0; i < 100; i++) {
			step();
		}
		assertEquals(TrainPhase.DOCKED, first.phase);
		run(() -> village(second) == c);
		List<Integer> seen = new ArrayList<>(List.of(village(second)));
		run(() -> {
			if (seen.getLast() != village(second)) {
				seen.add(village(second));
			}
			return seen.size() == 4;
		});
	}

	@Test
	void stopsThatWouldBlockAnotherTrainAreRefused() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		int c = scene.station(2000, 0, 1);
		TrainState first = scene.train(a, scene.line(a, b));
		scene.train(b, scene.line(b, c));
		assertTrue(TrainDispatch.setStops(scene.network, first, List.of(a, c)).isPresent());
	}

	@Test
	void stopsThatTheTrainCannotComeToAreRefused() {
		int a = scene.station(0, 0, 1);
		TrainState train = scene.train(a, scene.line(a, scene.station(1000, 0, 1)));
		int c = scene.station(3000, 0, 1);
		int d = scene.station(4000, 0, 1);
		scene.line(c, d);
		assertTrue(TrainDispatch.setStops(scene.network, train, List.of(c, d)).isPresent());
	}

	@Test
	void aRemovedLineSendsTheTrainBack() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		TrainState train = scene.train(a, scene.line(a, b));
		run(() -> train.distance > 400);
		scene.network.edges.removeIf(edge -> edge.stationVillageId == b);
		run(() -> train.phase == TrainPhase.DOCKED);
		assertEquals(a, village(train));
		assertEquals(b, train.service.nextStop());
	}

	@Test
	void aTrainStopsAtTheStationBeforeALineThatWentAway() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		int c = scene.station(2000, 0, 1);
		TrainState train = scene.train(a, scene.line(a, b));
		RailEdge second = scene.line(b, c);
		stops(train, a, c);
		run(() -> train.route.stream().anyMatch(part -> part.edgeId() == second.id));
		scene.network.edges.remove(second);
		run(() -> train.phase == TrainPhase.DOCKED);
		assertEquals(b, village(train));
	}

	@Test
	void theTrainsBehindALostTrackAlsoGoBack() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(3000, 0, 3);
		RailEdge line = scene.line(a, b);
		TrainState first = scene.train(a, line);
		TrainState second = scene.train(a, line);
		run(() -> moves(first) && moves(second) && Math.max(first.distance, second.distance) > 1500);
		TrainState ahead = first.distance > second.distance ? first : second;
		int track = ahead.route.get(ahead.route.size() - 2).edgeId();
		scene.network.edges.removeIf(edge -> edge.id == track);
		step();
		for (TrainState train : List.of(first, second)) {
			assertEquals(new DirectedEdge(line.id, true, 0), train.route.getFirst());
		}
		run(() -> first.phase == TrainPhase.DOCKED);
		run(() -> village(first) == b || village(second) == b);
	}

	@Test
	void theTrainThatWaitedLongestGoesFirst() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(1000, 0, 1);
		RailEdge line = scene.line(a, b);
		TrainState early = scene.train(a, line);
		TrainState late = scene.train(a, line);
		late.phaseTicks = 50;
		run(() -> moves(early) || moves(late));
		assertTrue(moves(late));
	}

	@Test
	void aTrainTooMuchForTheTracksIsRefused() {
		int a = scene.station(0, 0, 2);
		int b = scene.station(1000, 0, 1);
		RailEdge line = scene.line(a, b);
		scene.train(a, line);
		assertTrue(RailTraffic.hasRoom(scene.network, line));
		scene.train(a, line);
		assertFalse(RailTraffic.hasRoom(scene.network, line));
	}

	@Test
	void aTrainFacesItsNextLine() {
		int a = scene.station(0, 0, 1);
		int b = scene.station(1000, 0, 1);
		int c = scene.station(2000, 0, 1);
		TrainState train = scene.train(a, scene.line(a, b));
		scene.line(b, c);
		stops(train, a, b, c, b);
		run(() -> train.phase == TrainPhase.DOCKED && village(train) == b);
		assertEquals(scene.gate(b, CardinalDir.EAST).id(), train.atNode);
	}
}
