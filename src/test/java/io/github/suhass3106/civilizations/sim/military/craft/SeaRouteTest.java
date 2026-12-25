package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Beach;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Cell;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

class SeaRouteTest {
	private static final int SEA_LEVEL = 63;
	private static final int DEPTH = 4;
	private static final Pos WEST = new Pos(0, SEA_LEVEL, 0);
	private static final Pos EAST = new Pos(480, SEA_LEVEL, 0);

	private record Sea(IntBinaryOperator ground) implements WorldSampler {
		@Override
		public Land land(int x, int z) {
			return naturalY(x, z) < SEA_LEVEL ? Land.OCEAN : Land.FARMLAND;
		}

		@Override
		public String biome(int x, int z) {
			return "minecraft:ocean";
		}

		@Override
		public int naturalY(int x, int z) {
			return ground.applyAsInt(x, z);
		}

		@Override
		public int roughY(int x, int z) {
			return naturalY(x, z);
		}

		@Override
		public int seaLevel() {
			return SEA_LEVEL;
		}
	}

	private static Sea seaWithAShallowBar() {
		return new Sea((x, z) -> x >= 192 && x < 288 && z < 96 ? SEA_LEVEL - 2 : 30);
	}

	@Test
	void routeKeepsTheDepth() {
		Sea sea = seaWithAShallowBar();
		List<Pos> route = SeaRoute.find(sea, WEST, EAST, DEPTH).orElseThrow();
		assertEquals(WEST, route.getFirst());
		assertEquals(EAST, route.getLast());
		assertTrue(route.stream().allMatch(pos -> SEA_LEVEL - sea.naturalY(pos.x(), pos.z()) >= DEPTH));
		assertTrue(route.stream().anyMatch(pos -> pos.z() >= 96));
	}

	@Test
	void shallowShipTakesTheShortWay() {
		List<Pos> route = SeaRoute.find(seaWithAShallowBar(), WEST, EAST, 2).orElseThrow();
		assertTrue(route.stream().allMatch(pos -> Math.abs(pos.z()) <= SeaRoute.GRID));
	}

	@Test
	void wallOfAPlayerGivesBlockedAndANewRoute() {
		Sea sea = new Sea((x, z) -> 30);
		List<Pos> route = SeaRoute.find(sea, WEST, EAST, DEPTH).orElseThrow();
		Cell blocked = SeaRoute.firstBlocked(route, pos -> pos.x() == 200).orElseThrow();
		List<Pos> around = SeaRoute.find(sea, WEST, EAST, DEPTH, Set.of(blocked)).orElseThrow();
		assertNotEquals(route, around);
		assertTrue(around.stream().noneMatch(pos -> Cell.of(pos).equals(blocked)));
	}

	@Test
	void openRouteHasNoBlockedCell() {
		List<Pos> route = SeaRoute.find(new Sea((x, z) -> 30), WEST, EAST, DEPTH).orElseThrow();
		assertEquals(Optional.empty(), SeaRoute.firstBlocked(route, pos -> false));
	}

	@Test
	void landBetweenTwoSeasGivesNoRoute() {
		Sea sea = new Sea((x, z) -> x >= 192 && x < 288 ? 70 : 30);
		assertEquals(Optional.empty(), SeaRoute.find(sea, WEST, EAST, DEPTH));
	}

	@Test
	void beachIsDeepWaterBesideLand() {
		Sea sea = new Sea((x, z) -> x < 256 ? 30 : 70);
		Beach beach = SeaRoute.beach(sea, new Pos(400, 70, 0), DEPTH, 256).orElseThrow();
		assertEquals(Land.OCEAN, sea.land(beach.ship().x(), beach.ship().z()));
		assertEquals(Land.FARMLAND, sea.land(beach.shore().x(), beach.shore().z()));
		assertEquals(71, beach.shore().y());
	}

	@Test
	void noCoastMeansNoSeaGroup() {
		Pos goal = new Pos(400, 70, 0);
		assertEquals(Optional.empty(), SeaRoute.beach(new Sea((x, z) -> 70), goal, DEPTH, 256));
		assertEquals(Optional.empty(), SeaRoute.beach(new Sea((x, z) -> 30), goal, DEPTH, 256));
	}
}
