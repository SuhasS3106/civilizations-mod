package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class WreckDisplayGameTest {
	@GameTest(maxTicks = 40)
	public void wreckAppearsAndIsRemovedOnServerTick(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		CivWorldState state = CivServer.get(level.getServer()).state();
		BlockPos abs = context.absolutePos(new BlockPos(2, 2, 2));
		level.setBlockAndUpdate(abs, Blocks.AIR.defaultBlockState());
		WarRecords.Wreck wreck = new WarRecords.Wreck(
			98701, "test_craft", new Vec3d(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5),
			0, 10, state.lastTick + 10000);
		state.military.records.wrecks.add(wreck);

		context.runAfterDelay(2, () -> {
			context.assertTrue(level.getBlockState(abs).is(Blocks.IRON_BLOCK), "wreck block placed");
			state.military.records.wrecks.remove(wreck);
		});
		context.runAfterDelay(4, () -> {
			context.assertTrue(level.getBlockState(abs).isAir(), "wreck block removed");
			context.succeed();
		});
	}
}
