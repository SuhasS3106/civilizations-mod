package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.Pos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

public final class LoadedLandGameTest {
	private static final int FAR_AWAY = 1_000_000;

	@GameTest
	public void theLandOfTheTestIsLoaded(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos here = context.absolutePos(BlockPos.ZERO);
		context.assertTrue(LoadedLand.isLoaded(level, here), "the block is not loaded");
		context.assertTrue(LoadedLand.isLoaded(level, new Pos(here.getX(), here.getY(), here.getZ())),
			"the place is not loaded");
		context.assertTrue(LoadedLand.isLoaded(level, here.getX(), here.getZ()), "the column is not loaded");
		context.assertTrue(LoadedLand.isChunkLoaded(level, here.getX() >> 4, here.getZ() >> 4),
			"the chunk is not loaded");
		context.succeed();
	}

	@GameTest
	public void theQuestionDoesNotLoadFarLand(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos far = context.absolutePos(BlockPos.ZERO).offset(FAR_AWAY, 0, 0);
		context.assertFalse(LoadedLand.isLoaded(level, far), "the far land is loaded");
		context.assertFalse(LoadedLand.isLoaded(level, far), "the first question loaded the far land");
		context.succeed();
	}
}
