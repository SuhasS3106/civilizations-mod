package io.github.suhass3106.civilizations.sim.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoadNetworkTest {
	static final Pos CENTRE = new Pos(0, 65, 0);

	static Set<Pos> roadEast(int length) {
		Set<Pos> road = new HashSet<>();
		for (int x = 1; x <= length; x++) {
			road.add(new Pos(x, 64, 0));
		}
		return road;
	}

	@Test
	void isolatedPatchDoesNotCount() {
		Set<Pos> paths = roadEast(5);
		Set<Pos> patch = Set.of(new Pos(20, 64, 20), new Pos(21, 64, 20), new Pos(22, 64, 20));
		paths.addAll(patch);
		Set<Pos> network = RoadNetwork.connected(CENTRE, paths);
		assertEquals(roadEast(5), network);
		assertTrue(patch.stream().noneMatch(network::contains));
	}

	@Test
	void slopesStayConnected() {
		Set<Pos> paths = roadEast(2);
		paths.add(new Pos(3, 65, 0));
		paths.add(new Pos(4, 64, 0));
		assertEquals(paths, RoadNetwork.connected(CENTRE, paths));
	}

	@Test
	void gapsOfOneAndTwoColumnsStayConnected() {
		Set<Pos> paths = roadEast(2);
		paths.add(new Pos(4, 64, 0));
		paths.add(new Pos(7, 64, 0));
		assertEquals(paths, RoadNetwork.connected(CENTRE, paths));
	}

	@Test
	void gapOfThreeColumnsDoesNotConnect() {
		Set<Pos> paths = roadEast(2);
		paths.add(new Pos(6, 64, 0));
		Set<Pos> network = RoadNetwork.connected(CENTRE, paths);
		assertFalse(network.contains(new Pos(6, 64, 0)));
	}

	@Test
	void diagonalsDoNotConnect() {
		Set<Pos> paths = roadEast(2);
		paths.add(new Pos(3, 64, 1));
		assertFalse(RoadNetwork.connected(CENTRE, paths).contains(new Pos(3, 64, 1)));
	}

	@Test
	void bellTwoBlocksFromPathStillSeeds() {
		Pos centre = new Pos(0, 64, 0);
		Set<Pos> paths = new HashSet<>();
		for (int x = 2; x <= 8; x++) {
			paths.add(new Pos(x, 64, 0));
		}
		assertEquals(paths, RoadNetwork.connected(centre, paths, 3));
		assertTrue(RoadNetwork.connected(centre, paths).isEmpty());
	}

	@Test
	void roadsAroundALargeCentreBuildingSeed() {
		Set<Pos> square = new HashSet<>();
		for (int x = -8; x <= 8; x++) {
			for (int z = -8; z <= 8; z++) {
				square.add(new Pos(x, 65, z));
			}
		}
		Set<Pos> street = new HashSet<>();
		for (int x = 10; x <= 30; x++) {
			street.add(new Pos(x, 64, 0));
		}
		Set<Pos> paths = new HashSet<>(street);
		paths.add(new Pos(20, 64, 20));
		assertEquals(street, RoadNetwork.connected(CENTRE, square, paths, 3));
		assertTrue(RoadNetwork.connected(CENTRE, paths, 3).isEmpty());
	}

	@Test
	void noPathNearCentreMeansEmptyNetwork() {
		assertTrue(RoadNetwork.connected(CENTRE, Set.of(new Pos(10, 64, 10))).isEmpty());
	}
}
