package io.github.suhass3106.civilizations.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TelegraphPoles {
	private TelegraphPoles() {
	}

	public static void placeLoaded(ServerLevel level, CivWorldState state) {
		for (Kingdom kingdom : state.kingdoms) {
			for (Telegraph.Line line : Telegraph.lines(state, kingdom)) {
				for (Pos pole : Telegraph.polePositions(state, line)) {
					BlockPos base = new BlockPos(pole.x(), pole.y(), pole.z());
					if (!level.isLoaded(base)) {
						continue;
					}
					int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pole.x(), pole.z());
					BlockPos ground = new BlockPos(pole.x(), surface, pole.z());
					if (level.getBlockState(ground).isAir()) {
						level.setBlockAndUpdate(ground, Blocks.OAK_FENCE.defaultBlockState());
						level.setBlockAndUpdate(ground.above(), Blocks.OAK_FENCE.defaultBlockState());
						level.setBlockAndUpdate(ground.above(2),
							line.cut() ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
					}
				}
			}
		}
	}
}
