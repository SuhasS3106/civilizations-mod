package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

class FlagGroundTest {
	private static final Pos FLAG = new Pos(0, 65, 0);

	private record Land(IntBinaryOperator height, BiPredicate<Integer, Integer> wet, String water, String ground)
			implements TerrainView {
		@Override
		public String blockAt(Pos pos) {
			int surface = surfaceY(pos.x(), pos.z());
			if (pos.y() <= surface) {
				return ground;
			}
			return pos.y() == surface + 1 && wet.test(pos.x(), pos.z()) ? water : ConstructionPlanner.AIR;
		}

		@Override
		public int surfaceY(int x, int z) {
			return height.applyAsInt(x, z);
		}

		@Override
		public boolean isLoose(String block) {
			return false;
		}

		@Override
		public boolean isAttachment(String block) {
			return false;
		}
	}

	private static Land hills(IntBinaryOperator height) {
		return new Land(height, (x, z) -> false, "", "minecraft:grass_block");
	}

	private static Land flooded(BiPredicate<Integer, Integer> wet, IntBinaryOperator height, String water) {
		return new Land(height, wet, water, "minecraft:grass_block");
	}

	private static Optional<FlagRefusal> refusal(TerrainView land) {
		return FlagGround.refusal(land, FLAG);
	}

	@Test
	void flatDryGroundIsAccepted() {
		assertEquals(Optional.empty(), refusal(hills((x, z) -> 64)));
	}

	@Test
	void eightBlocksOfHeightAreAccepted() {
		assertEquals(Optional.empty(), refusal(hills((x, z) -> x == 24 && z == 0 ? 72 : 64)));
	}

	@Test
	void nineBlocksOfHeightAreRefused() {
		assertEquals(Optional.of(FlagRefusal.UNEVEN_GROUND), refusal(hills((x, z) -> x == 24 && z == 0 ? 73 : 64)));
	}

	@Test
	void aCliffOutsideTheCircleDoesNotMatter() {
		assertEquals(Optional.empty(), refusal(hills((x, z) -> x == 25 || x == 20 && z == 20 ? 100 : 64)));
	}

	@Test
	void aFlagBelowOrAboveTheSurfaceIsRefused() {
		assertEquals(Optional.of(FlagRefusal.NOT_ON_GROUND), refusal(hills((x, z) -> 70)));
		assertEquals(Optional.of(FlagRefusal.NOT_ON_GROUND), refusal(hills((x, z) -> 60)));
	}

	@Test
	void aFlagInWaterIsRefused() {
		for (String water : new String[] {"minecraft:water[level=0]", "minecraft:seagrass", "minecraft:lava[level=0]"}) {
			assertEquals(Optional.of(FlagRefusal.WET_GROUND),
				refusal(flooded((x, z) -> x == 0 && z == 0, (x, z) -> 64, water)), water);
		}
	}

	@Test
	void aFlagOnIceIsRefused() {
		assertEquals(Optional.of(FlagRefusal.WET_GROUND),
			refusal(new Land((x, z) -> 64, (x, z) -> false, "", "minecraft:ice")));
	}

	@Test
	void aDeepRiverNextToTheFlagIsAccepted() {
		assertEquals(Optional.empty(),
			refusal(flooded((x, z) -> x > 14, (x, z) -> x > 14 ? 40 : 64, "minecraft:water[level=0]")));
	}

	@Test
	void aSmallIslandIsRefused() {
		assertEquals(Optional.of(FlagRefusal.WET_GROUND),
			refusal(flooded((x, z) -> Math.hypot(x, z) > 10, (x, z) -> 64, "minecraft:water[level=0]")));
	}
}
