package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class RoadRouteTest {
	private static final RoadRoute.Terrain FLAT = (x, z) -> OptionalInt.of(64);

	@Test
	void straightRoadOnFlatGroundIsTheShortestWalk() {
		Optional<List<Pos>> path = RoadRoute.find(new Pos(0, 64, 0), new Pos(5, 64, 0), FLAT);
		assertTrue(path.isPresent());
		assertEquals(6, path.get().size());
		assertEquals(new Pos(0, 64, 0), path.get().get(0));
		assertEquals(new Pos(5, 64, 0), path.get().get(5));
	}

	@Test
	void roadAroundAWallUsesTheGap() {
		RoadRoute.Terrain wall = (x, z) -> x == 3 && z != 8 ? OptionalInt.empty() : OptionalInt.of(64);
		Optional<List<Pos>> path = RoadRoute.find(new Pos(0, 64, 0), new Pos(6, 64, 0), wall);
		assertTrue(path.isPresent());
		assertTrue(path.get().stream().anyMatch(p -> p.x() == 3 && p.z() == 8));
	}

	@Test
	void fullyWalledOffHasNoRoute() {
		RoadRoute.Terrain wall = (x, z) -> x == 3 ? OptionalInt.empty() : OptionalInt.of(64);
		assertFalse(RoadRoute.find(new Pos(0, 64, 0), new Pos(6, 64, 0), wall).isPresent());
	}

	@Test
	void cliffHigherThanOneBlockBlocksTheRoad() {
		RoadRoute.Terrain cliff = (x, z) -> OptionalInt.of(x == 3 ? 70 : 64);
		assertFalse(RoadRoute.find(new Pos(0, 64, 0), new Pos(6, 64, 0), cliff).isPresent());
	}

	@Test
	void assignedLinkGetsThePathAndWorks() {
		Link link = new Link(2, 1, LinkKind.ROAD, LinkState.NO_ROUTE, 6);
		RoadRoute.assign(link, new Pos(0, 64, 0), new Pos(5, 64, 0), FLAT);
		assertEquals(LinkState.WORKING, link.state);
		assertEquals(6, link.path.size());
	}

	@Test
	void unreachableLinkGetsNoRoute() {
		Link link = new Link(2, 1, LinkKind.ROAD, LinkState.WORKING, 6);
		RoadRoute.Terrain wall = (x, z) -> x == 3 ? OptionalInt.empty() : OptionalInt.of(64);
		RoadRoute.assign(link, new Pos(0, 64, 0), new Pos(6, 64, 0), wall);
		assertEquals(LinkState.NO_ROUTE, link.state);
		assertTrue(link.path.isEmpty());
	}

	@Test
	void sameStartAndGoalGivesOneBlock() {
		Optional<List<Pos>> path = RoadRoute.find(new Pos(2, 64, 2), new Pos(2, 64, 2), FLAT);
		assertEquals(List.of(new Pos(2, 64, 2)), path.orElseThrow());
	}
}
