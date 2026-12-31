package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.RailScene;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ServiceTest {
	private final RailScene scene = new RailScene();
	private final int a = scene.station(0, 0, 2);
	private final int b = scene.station(1000, 0, 2);
	private final int c = scene.station(2000, 0, 2);
	private final TrainState train = scene.train(a, scene.line(a, b));

	private Optional<String> set(Integer... stops) {
		return TrainDispatch.setStops(scene.network, train, List.of(stops));
	}

	@Test
	void afterTheLastStopComesTheFirst() {
		Service service = new Service(List.of(a, b, c), 1);
		assertEquals(b, service.nextStop());
		assertEquals(a, service.previousStop());
		assertEquals(c, service.advance().nextStop());
		assertEquals(a, service.advance().advance().nextStop());
		assertEquals(c, service.advance().advance().previousStop());
	}

	@Test
	void aNewTrainGoesBetweenTheEndsOfItsLine() {
		assertEquals(new Service(List.of(a, b), 1), train.service);
	}

	@Test
	void aServiceNeedsTwoDifferentStops() {
		assertTrue(set(a).isPresent());
		assertTrue(set(a, a).isPresent());
	}

	@Test
	void twoEqualStopsInARowAreRefused() {
		scene.line(b, c);
		assertTrue(set(a, b, b).isPresent());
		assertTrue(set(a, b, c, a).isPresent());
		assertEquals(Optional.empty(), set(a, b, c, b));
	}

	@Test
	void aStationWithoutAWayIsRefused() {
		assertTrue(set(a, c).isPresent());
		assertTrue(set(a, 99).isPresent());
		assertEquals(List.of(a, b), train.service.stops());
	}

	@Test
	void theTrainGoesFirstToAStopWhereItIsNot() {
		scene.line(b, c);
		assertEquals(Optional.empty(), set(a, c));
		assertEquals(c, train.service.nextStop());
		assertEquals(Optional.empty(), set(c, b));
		assertEquals(c, train.service.nextStop());
	}
}
