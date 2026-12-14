package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class WorldRailTerrainGameTest {
	private static Pos origin(GameTestHelper h) {
		BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
		return new Pos(at.getX(), at.getY(), at.getZ());
	}

	@GameTest(setupTicks = 0)
	public void graniteAndTuffAreRemovable(GameTestHelper h) {
		WorldRailTerrain terrain = new WorldRailTerrain(h.getLevel());
		Pos pos = origin(h);
		h.assertTrue(terrain.removable(pos, "minecraft:granite"), "granite is not removable");
		h.assertTrue(terrain.removable(pos, "minecraft:tuff"), "tuff is not removable");
		h.assertTrue(terrain.removable(pos, "civilizations:ballast_layer[layers=4]"), "the bed is not removable");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void chestIsNotRemovable(GameTestHelper h) {
		WorldRailTerrain terrain = new WorldRailTerrain(h.getLevel());
		h.assertFalse(terrain.removable(origin(h), "minecraft:chest[facing=north]"), "a chest is removable");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void planksOutsideAMineshaftAreNotRemovable(GameTestHelper h) {
		WorldRailTerrain terrain = new WorldRailTerrain(h.getLevel());
		h.assertFalse(terrain.removable(origin(h), "minecraft:oak_planks"), "planks are removable");
		h.assertFalse(terrain.removable(origin(h), "minecraft:oak_fence"), "a fence is removable");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void gravelIsAGravityBlockAndWaterIsAFluid(GameTestHelper h) {
		WorldRailTerrain terrain = new WorldRailTerrain(h.getLevel());
		h.assertTrue(terrain.gravity("minecraft:gravel"), "gravel does not fall");
		h.assertTrue(terrain.fluid("minecraft:water[level=0]"), "water is not a fluid");
		h.assertFalse(terrain.fluid("minecraft:stone"), "stone is a fluid");
		h.succeed();
	}
}
