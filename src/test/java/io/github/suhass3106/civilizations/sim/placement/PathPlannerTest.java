package io.github.suhass3106.civilizations.sim.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.placement.PathGround.Column;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PathPlannerTest {
	private static final int Y = 64;
	private static final PathGround FLAT = (x, z) -> Column.land(Y);
	private static final Pos NORTH = new Pos(0, 0, -1);
	private static final Pos SOUTH = new Pos(0, 0, 1);

	private static Set<Pos> road(int fromX, int toX, int fromZ, int toZ) {
		Set<Pos> road = new HashSet<>();
		for (int x = fromX; x <= toX; x++) {
			for (int z = fromZ; z <= toZ; z++) {
				road.add(new Pos(x, Y, z));
			}
		}
		return road;
	}

	private static Set<Pos> town() {
		return road(-1, 1, -30, 30);
	}

	private static Pos entrance(int x, int z) {
		return new Pos(x, Y + 1, z);
	}

	private static PathGround blocked(PathGround ground, int fromX, int toX, int fromZ, int toZ) {
		return (x, z) -> x >= fromX && x <= toX && z >= fromZ && z <= toZ ? Column.BLOCKED : ground.at(x, z);
	}

	private static void assertStraightLegs(PathPlan plan) {
		for (int i = 1; i < plan.line().size(); i++) {
			Pos from = plan.line().get(i - 1);
			Pos to = plan.line().get(i);
			assertEquals(1, Math.abs(to.x() - from.x()) + Math.abs(to.z() - from.z()), "diagonal step at " + from);
			assertTrue(Math.abs(to.y() - from.y()) <= 1, "high step at " + from);
		}
	}

	private static void assertConnected(PathPlan plan, Pos entrance, Set<Pos> town) {
		assertTrue(RoadNetwork.touches(entrance, plan.blocks()), "the path touches the entrance");
		Set<Pos> all = plan.joinedTo(town);
		Pos bell = new Pos(0, Y + 1, 0);
		assertTrue(RoadNetwork.connected(bell, all).containsAll(plan.blocks()), "the path is a part of the network");
	}

	@Test
	void entranceInLineWithTheRoadGetsAStraightPath() {
		Pos entrance = entrance(0, 100);
		PathPlan plan = PathPlanner.plan(entrance, NORTH, town(), FLAT).orElseThrow();
		assertEquals(0, plan.corners());
		assertEquals(new Pos(0, Y, 98), plan.line().getFirst());
		assertEquals(new Pos(0, Y, 31), plan.line().getLast());
		assertStraightLegs(plan);
		assertConnected(plan, entrance, town());
	}

	@Test
	void firstLegGoesAwayFromTheEntrance() {
		Set<Pos> town = road(-30, 0, -1, 1);
		Pos entrance = entrance(50, 80);
		PathPlan plan = PathPlanner.plan(entrance, NORTH, town, blocked(FLAT, 0, 45, 60, 100)).orElseThrow();
		assertEquals(1, plan.corners());
		assertEquals(50, plan.line().get(20).x());
		assertStraightLegs(plan);
		assertConnected(plan, entrance, town);
	}

	@Test
	void firstLegGoesAlongTheFront() {
		Set<Pos> town = road(-30, 0, -1, 1);
		Pos entrance = entrance(50, 80);
		PathPlan plan = PathPlanner.plan(entrance, NORTH, town, blocked(FLAT, 40, 60, 0, 60)).orElseThrow();
		assertEquals(1, plan.corners());
		assertEquals(78, plan.line().get(20).z());
		assertStraightLegs(plan);
		assertConnected(plan, entrance, town);
	}

	@Test
	void flatterLWins() {
		Set<Pos> town = road(0, 0, 0, 0);
		PathGround bumpyNorthLeg = (x, z) -> Column.land(x > 40 && z % 4 == 0 && z < 60 ? Y + 1 : Y);
		PathPlan plan = PathPlanner.plan(entrance(50, 80), NORTH, town, bumpyNorthLeg).orElseThrow();
		assertEquals(1, plan.corners());
		assertEquals(78, plan.line().get(20).z());
	}

	@Test
	void shorterLWins() {
		Set<Pos> town = town();
		town.addAll(road(2, 20, 28, 30));
		PathPlan plan = PathPlanner.plan(entrance(60, 100), NORTH, town, FLAT).orElseThrow();
		assertEquals(1, plan.corners());
		int northLeg = 98 - 30;
		int westLeg = 60 - 21;
		assertEquals(1 + northLeg + westLeg, plan.line().size());
	}

	@Test
	void blockedLGetsTheFewestCorners() {
		Set<Pos> town = road(0, 0, 0, 0);
		PathGround ground = blocked(blocked(FLAT, 45, 55, 20, 30), -5, 5, 20, 30);
		Pos entrance = entrance(50, 80);
		PathPlan plan = PathPlanner.plan(entrance, NORTH, town, ground).orElseThrow();
		assertEquals(2, plan.corners());
		assertStraightLegs(plan);
		assertConnected(plan, entrance, Set.of(new Pos(0, Y, 0)));
		assertTrue(plan.blocks().stream().noneMatch(p -> ground.at(p.x(), p.z()).equals(Column.BLOCKED)));
	}

	@Test
	void blockedLFarFromTheTownGetsTwoCorners() {
		PathGround ground = blocked(blocked(FLAT, 130, 150, 30, 40), -40, -30, 130, 150);
		PathPlan plan = PathPlanner.plan(entrance(140, 142), NORTH, road(0, 0, 0, 0),
			blocked(ground, 20, 30, 120, 160)).orElseThrow();
		assertEquals(2, plan.corners());
		assertStraightLegs(plan);
	}

	@Test
	void refusedWhenAWallIsRoundTheTown() {
		PathGround ground = (x, z) -> Math.max(Math.abs(x), Math.abs(z)) == 60 ? Column.BLOCKED : Column.land(Y);
		assertEquals(Optional.empty(), PathPlanner.plan(entrance(50, 100), NORTH, town(), ground));
	}

	private static final int WORK = 500;
	private static final int ONE_STEP = 40;

	private static void assertSmallPartsFindTheSame(PathGround ground, Set<Pos> town) {
		AtomicInteger reads = new AtomicInteger();
		PathPlanner planner = PathPlanner.start(entrance(50, 100), NORTH, town, (x, z) -> {
			reads.incrementAndGet();
			return ground.at(x, z);
		});
		int parts = 0;
		while (!planner.isFinished()) {
			int before = reads.get();
			long work = planner.search(WORK);
			assertTrue(work <= WORK + ONE_STEP, "work in one part: " + work);
			assertTrue(reads.get() - before <= WORK + ONE_STEP, "columns in one part: " + (reads.get() - before));
			parts++;
		}
		assertTrue(parts > 1, "the search is not divided");
		assertEquals(PathPlanner.plan(entrance(50, 100), NORTH, town, ground), planner.result());
	}

	@Test
	void searchInPartsHasALimitForEachPart() {
		assertSmallPartsFindTheSame(FLAT, town());
		assertSmallPartsFindTheSame(blocked(blocked(FLAT, 45, 55, 20, 30), -5, 5, 20, 30), road(0, 0, 0, 0));
		assertSmallPartsFindTheSame((x, z) -> Math.max(Math.abs(x), Math.abs(z)) == 60 ? Column.BLOCKED : Column.land(Y),
			town());
	}

	@Test
	void refusedWithoutARoad() {
		assertEquals(Optional.empty(), PathPlanner.plan(entrance(50, 100), NORTH, Set.of(), FLAT));
	}

	@Test
	void refusedOverACliff() {
		PathGround cliff = (x, z) -> Column.land(z > 60 ? Y : Y + 12);
		assertEquals(Optional.empty(), PathPlanner.plan(entrance(0, 100), NORTH, town(), cliff));
	}

	@Test
	void pathFollowsASlope() {
		PathGround slope = (x, z) -> Column.land(Y + Math.clamp((90 - z) / 3, 0, 10));
		Set<Pos> town = new HashSet<>();
		road(-1, 1, -30, 30).forEach(p -> town.add(p.offset(0, 10, 0)));
		PathPlan plan = PathPlanner.plan(entrance(0, 100), NORTH, town, slope).orElseThrow();
		assertStraightLegs(plan);
		assertEquals(Y + 10, plan.line().getLast().y());
	}

	@Test
	void shortShallowWaterGetsADeck() {
		PathGround ford = (x, z) -> z >= 50 && z <= 57 ? Column.water(Y, 2) : Column.land(Y);
		PathPlan plan = PathPlanner.plan(entrance(0, 100), NORTH, town(), ford).orElseThrow();
		assertEquals(0, plan.corners());
		assertEquals(24, plan.deck().size());
		assertTrue(plan.blocks().containsAll(plan.deck()));
	}

	@Test
	void deepOrWideWaterIsAnObstacle() {
		PathGround deep = (x, z) -> z >= 50 && z <= 57 ? Column.water(Y, 6) : Column.land(Y);
		PathGround wide = (x, z) -> z >= 40 && z <= 60 ? Column.water(Y, 2) : Column.land(Y);
		assertEquals(Optional.empty(), PathPlanner.plan(entrance(0, 100), NORTH, town(), deep));
		assertEquals(Optional.empty(), PathPlanner.plan(entrance(0, 100), NORTH, town(), wide));
	}

	@Test
	void pathIsThreeBlocksWideWithAFullCorner() {
		Set<Pos> town = road(0, 0, 0, 0);
		PathPlan plan = PathPlanner.plan(entrance(50, 80), NORTH, town, FLAT).orElseThrow();
		Pos corner = plan.line().stream().filter(p -> p.x() == 50 && p.z() == 0 || p.x() == 0 && p.z() == 78)
			.findFirst().orElseThrow();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				assertTrue(plan.blocks().contains(corner.offset(dx, 0, dz)));
			}
		}
		assertFalse(plan.blocks().contains(new Pos(0, Y, 0)), "the path replaces the road");
	}

	@Test
	void entranceCanLookAwayFromTheTown() {
		Pos entrance = entrance(0, 100);
		PathGround dock = blocked(FLAT, -10, 10, 80, 100);
		PathPlan plan = PathPlanner.plan(entrance, SOUTH, town(), dock).orElseThrow();
		assertEquals(2, plan.corners());
		assertStraightLegs(plan);
	}

	@Test
	void boxesOfAFlatLAreItsTwoLegs() {
		PathPlan plan = PathPlanner.plan(entrance(50, 80), NORTH, road(0, 0, 0, 0), FLAT).orElseThrow();
		List<Pos> boxes = plan.boxes();
		assertEquals(4, boxes.size());
		assertTrue(boxes.stream().allMatch(p -> p.y() == Y));
	}
}
