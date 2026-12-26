package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import java.util.OptionalDouble;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public record DryGround(ServerLevel level) implements AirDrop.Ground {
	@Override
	public OptionalDouble dry(double x, double z) {
		BlockPos column = new BlockPos(Mth.floor(x), level.getMinY(), Mth.floor(z));
		if (!level.isLoaded(column)) {
			return OptionalDouble.empty();
		}
		BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
		BlockState floor = level.getBlockState(feet.below());
		boolean isFree = level.getFluidState(feet.below()).isEmpty() && level.getFluidState(feet).isEmpty()
			&& !floor.is(BlockTags.LEAVES) && !floor.is(BlockTags.CAMPFIRES)
			&& !floor.getCollisionShape(level, feet.below()).isEmpty();
		return isFree ? OptionalDouble.of(feet.getY()) : OptionalDouble.empty();
	}
}
