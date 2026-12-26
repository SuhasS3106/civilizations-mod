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

	private static BlockPos foot(ServerLevel level, int x, int z) {
		BlockPos foot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		while (isPolePart(level, foot.below())) {
			foot = foot.below();
		}
		return foot;
	}

	private static boolean isPolePart(ServerLevel level, BlockPos place) {
		return level.getBlockState(place).is(Blocks.OAK_FENCE) || level.getBlockState(place).is(Blocks.IRON_BARS);
	}

	public static void placeLoaded(ServerLevel level, CivWorldState state) {
		for (Kingdom kingdom : state.kingdoms) {
			for (Telegraph.Line line : Telegraph.lines(state, kingdom)) {
				for (Pos pole : Telegraph.polePositions(state, line)) {
					BlockPos base = new BlockPos(pole.x(), pole.y(), pole.z());
					if (!level.isLoaded(base)) {
						continue;
					}
					BlockPos ground = foot(level, pole.x(), pole.z());
					if (level.getBlockState(ground).isAir() || isPolePart(level, ground)) {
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
