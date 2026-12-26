package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import java.util.function.IntPredicate;
import org.junit.jupiter.api.Test;

class OutpostGroundTest {
	private static final Pos NEAR = new Pos(0, 65, 0);

	private record Hills(IntBinaryOperator height, IntPredicate wetX) implements TerrainView {
		@Override
		public String blockAt(Pos pos) {
			int surface = surfaceY(pos.x(), pos.z());
			if (pos.y() <= surface) {
				return "minecraft:grass_block";
			}
			if (pos.y() == surface + 1 && wetX.test(pos.x())) {
				return "minecraft:water[level=0]";
			}
			return pos.y() <= surface + 5 && pos.x() == 0 ? "minecraft:oak_log" : ConstructionPlanner.AIR;
		}

		@Override
		public int surfaceY(int x, int z) {
			return height.applyAsInt(x, z);
		}

		@Override
		public boolean isLoose(String block) {
			return block.equals("minecraft:oak_log");
		}

		@Override
		public boolean isAttachment(String block) {
			return false;
		}
	}

	private static Hills hills(IntBinaryOperator height) {
		return new Hills(height, x -> false);
	}

	private static Optional<OutpostGround> find(TerrainView terrain) {
		return OutpostGround.find(terrain, NEAR, pos -> true);
	}

	@Test
	void flatLandIsUsedWhereTheRulerStands() {
		OutpostGround ground = find(hills((x, z) -> 64)).orElseThrow();
		assertEquals(NEAR, ground.centre());
	}

	@Test
	void theTrackIsOneNetworkFromTheCentre() {
		OutpostGround ground = find(hills((x, z) -> 64 + Math.floorDiv(x, 6))).orElseThrow();
		assertEquals(ground.track(), RoadNetwork.connected(ground.centre(), ground.track()));
	}

	@Test
	void theFlattestPlaceNearTheRulerIsUsed() {
		OutpostGround ground = find(hills((x, z) -> x < 0 ? 64 - x / 4 : 64)).orElseThrow();
		assertTrue(ground.centre().x() > 0);
	}

	@Test
	void steepLandHasNoPlace() {
		assertEquals(Optional.empty(), find(hills((x, z) -> 64 + 2 * x + 2 * z)));
	}

	@Test
	void waterHasNoPlace() {
		assertEquals(Optional.empty(), find(new Hills((x, z) -> 40, x -> true)));
	}

	@Test
	void aPlaceOutsideTheLandIsNotUsed() {
		assertEquals(Optional.empty(), OutpostGround.find(hills((x, z) -> 64), NEAR, pos -> false));
	}

	@Test
	void aTrackBesideACampTouchesTheEntranceOnEachSide() {
		for (Pos outward : List.of(new Pos(0, 0, -1), new Pos(1, 0, 0), new Pos(0, 0, 1), new Pos(-1, 0, 0))) {
			List<OutpostGround> grounds = OutpostGround.beside(hills((x, z) -> 64), NEAR, outward, pos -> true).toList();
			assertFalse(grounds.isEmpty());
			for (OutpostGround ground : grounds) {
				assertTrue(RoadNetwork.touches(NEAR, ground.track()));
				assertTrue(ground.track().stream().allMatch(p -> p.x() * outward.x() + p.z() * outward.z() > 0));
			}
		}
	}

	@Test
	void aTrackBesideACampStaysOnTheLand() {
		assertEquals(0, OutpostGround.beside(hills((x, z) -> 64), NEAR, new Pos(1, 0, 0), pos -> false).count());
	}

	@Test
	void theTrackWorkClearsTreesAndThenMakesAPath() {
		Hills terrain = hills((x, z) -> 64);
		OutpostGround ground = find(terrain).orElseThrow();
		List<WorkItem> work = ground.trackWork(terrain);
		long clears = work.stream().filter(i -> i.kind() == WorkKind.CLEAR).count();
		assertEquals(5L * ground.track().stream().filter(p -> p.x() == 0).count(), clears);
		assertTrue(work.subList(0, (int) clears).stream().allMatch(i -> i.kind() == WorkKind.CLEAR));
		assertEquals(ground.track().size(), work.size() - clears);
		assertTrue(work.subList((int) clears, work.size()).stream()
			.allMatch(i -> i.targetBlock().equals("minecraft:dirt_path") && ground.track().contains(i.pos())));
	}
}
