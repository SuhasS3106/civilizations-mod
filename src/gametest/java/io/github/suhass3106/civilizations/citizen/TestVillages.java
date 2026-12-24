package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Set;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class TestVillages {
	private static final int CLEAR_HEIGHT = 8;
	private static final long REAL_TICK_NANOS = 50_000_000;
	private static final long PAUSE_NANOS = 500_000;

	private static void forceChunks(net.minecraft.gametest.framework.GameTestHelper context) {
		net.minecraft.core.BlockPos base = context.absolutePos(net.minecraft.core.BlockPos.ZERO);
		int minCx = ((base.getX() - 2) >> 4) - 1;
		int maxCx = ((base.getX() + 20) >> 4) + 1;
		int minCz = ((base.getZ() - 2) >> 4) - 1;
		int maxCz = ((base.getZ() + 20) >> 4) + 1;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				ForcedChunks.force(context.getLevel(), cx, cz);
			}
		}
	}

	public static void assertEntityTicking(net.minecraft.gametest.framework.GameTestHelper context) {
		net.minecraft.core.BlockPos base = context.absolutePos(net.minecraft.core.BlockPos.ZERO);
		int minCx = (base.getX() - 2) >> 4;
		int maxCx = (base.getX() + 20) >> 4;
		int minCz = (base.getZ() - 2) >> 4;
		int maxCz = (base.getZ() + 20) >> 4;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				net.minecraft.core.BlockPos sample = new net.minecraft.core.BlockPos((cx << 4) + 8, base.getY(), (cz << 4) + 8);
				context.assertTrue(becomesEntityTicking(context.getLevel(), sample),
					"chunk " + cx + "," + cz + " is not entity ticking");
			}
		}
	}

	private static boolean becomesEntityTicking(ServerLevel level, net.minecraft.core.BlockPos pos) {
		long end = System.nanoTime() + REAL_TICK_NANOS;
		while (!level.isPositionEntityTicking(pos) && System.nanoTime() < end) {
			if (!level.getChunkSource().pollTask()) {
				LockSupport.parkNanos(PAUSE_NANOS);
			}
		}
		return level.isPositionEntityTicking(pos);
	}

	public static void floor(net.minecraft.gametest.framework.GameTestHelper context) {
		forceChunks(context);
		net.minecraft.core.BlockPos base = context.absolutePos(net.minecraft.core.BlockPos.ZERO);
		for (int x = -2; x <= 20; x++) {
			for (int z = -2; z <= 20; z++) {
				context.getLevel().setBlock(base.offset(x, 0, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
				for (int y = 1; y <= CLEAR_HEIGHT; y++) {
					context.getLevel().setBlock(base.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	private TestVillages() {
	}

	public static Village contented(MinecraftServer server, int id, Pos centre) {
		Village village = new Village(id, "Test " + id, centre, 1L);
		village.food = 1_000_000_000L;
		village.taxRate = 0;
		village.jobTargets.put(Job.BUILDER, 100);
		village.buildings.add(new Building(village.newId(), Building.HOUSE, 1, centre, 0, Set.of(), 1000, 0));
		TestKingdoms.npc(CivServer.get(server).state(), village);
		return village;
	}
}
