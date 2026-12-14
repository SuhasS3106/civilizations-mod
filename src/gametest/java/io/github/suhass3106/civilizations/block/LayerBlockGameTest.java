package io.github.suhass3106.civilizations.block;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class LayerBlockGameTest {
	private static BlockState layers(LayerBlock block, int n) {
		return block.defaultBlockState().setValue(LayerBlock.LAYERS, n);
	}

	@GameTest(setupTicks = 0)
	public void shapeHeightFollowsLayers(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, layers(CivBlocks.BALLAST_LAYER, 5));
		BlockPos absolute = h.absolutePos(pos);
		double top = h.getBlockState(pos).getCollisionShape(h.getLevel(), absolute).max(Direction.Axis.Y);
		h.assertValueEqual(top, 5 / 16.0, "collision top");
		h.succeed();
	}

	@GameTest(maxTicks = 100)
	public void waterDoesNotWashAwayALayer(GameTestHelper h) {
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		BlockPos layer = new BlockPos(1, 1, 1);
		h.setBlock(layer, layers(CivBlocks.BALLAST_LAYER, 1));
		h.setBlock(new BlockPos(0, 1, 1), Blocks.WATER);
		h.runAfterDelay(40, () -> {
			h.assertBlockPresent(CivBlocks.BALLAST_LAYER, layer);
			h.succeed();
		});
	}

	@GameTest(setupTicks = 0)
	public void noSpawnOnAFullLayer(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, layers(CivBlocks.GRASS_LAYER, 16));
		h.assertTrue(!h.getBlockState(pos).isValidSpawn(h.getLevel(), h.absolutePos(pos), EntityTypes.ZOMBIE),
			"zombie may not spawn on a full layer");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void onlyAFullLayerOccludes(GameTestHelper h) {
		BlockState neighbour = Blocks.STONE.defaultBlockState();
		h.assertTrue(Block.shouldRenderFace(neighbour, layers(CivBlocks.STONE_BRICK_LAYER, 15), Direction.EAST),
			"a 15-layer block shows the face of its neighbour");
		h.assertTrue(!Block.shouldRenderFace(neighbour, layers(CivBlocks.STONE_BRICK_LAYER, 16), Direction.EAST),
			"a 16-layer block hides the face of its neighbour");
		h.succeed();
	}

	@GameTest
	public void breakingDropsNothing(GameTestHelper h) {
		BlockPos pos = new BlockPos(1, 1, 1);
		h.setBlock(pos, layers(CivBlocks.BALLAST_LAYER, 8));
		h.getLevel().destroyBlock(h.absolutePos(pos), true);
		h.runAfterDelay(5, () -> {
			h.assertEntityNotPresent(EntityTypes.ITEM);
			h.succeed();
		});
	}

	@GameTest(setupTicks = 0)
	public void layersAreInTheRailBedTag(GameTestHelper h) {
		for (LayerBlock block : new LayerBlock[] {CivBlocks.BALLAST_LAYER, CivBlocks.STONE_BRICK_LAYER,
				CivBlocks.GRASS_LAYER}) {
			h.assertTrue(block.defaultBlockState().is(CivBlocks.RAIL_BED), block + " is in rail_bed");
		}
		h.assertValueEqual(LayerBlock.state("civilizations:ballast_layer", 7),
			"civilizations:ballast_layer[layers=7]", "state text");
		h.succeed();
	}
}
