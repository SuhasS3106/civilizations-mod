package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Set;
import net.minecraft.server.MinecraftServer;

final class TestVillages {
	private static final int CLEAR_HEIGHT = 8;

	private static final java.util.Map<Long, Integer> FORCE_COUNTS = new java.util.HashMap<>();

	private static void forceChunks(net.minecraft.gametest.framework.GameTestHelper context, boolean forced) {
		net.minecraft.core.BlockPos base = context.absolutePos(net.minecraft.core.BlockPos.ZERO);
		for (int cx = (base.getX() - 2) >> 4; cx <= (base.getX() + 50) >> 4; cx++) {
			for (int cz = (base.getZ() - 2) >> 4; cz <= (base.getZ() + 20) >> 4; cz++) {
				long key = net.minecraft.world.level.ChunkPos.pack(cx, cz);
				int count = FORCE_COUNTS.merge(key, forced ? 1 : -1, Integer::sum);
				if (forced || count <= 0) {
					context.getLevel().setChunkForced(cx, cz, forced);
				}
				if (count <= 0) {
					FORCE_COUNTS.remove(key);
				}
			}
		}
	}

	static void release(net.minecraft.gametest.framework.GameTestHelper context) {
		forceChunks(context, false);
	}

	static void floor(net.minecraft.gametest.framework.GameTestHelper context) {
		forceChunks(context, true);
		net.minecraft.core.BlockPos base = context.absolutePos(net.minecraft.core.BlockPos.ZERO);
		for (int x = -2; x <= 50; x++) {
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

	static Village contented(MinecraftServer server, int id, Pos centre) {
		Village village = new Village(id, "Test " + id, centre, 1L);
		village.status = Village.Status.RULED;
		village.food = 1_000_000_000L;
		village.taxRate = 0;
		village.jobTargets.put(Job.BUILDER, 100);
		village.buildings.add(new Building(village.newId(), Building.HOUSE, 1, centre, 0, Set.of(), false, 1000, 0));
		CivServer.get(server).state().villages.add(village);
		return village;
	}
}
