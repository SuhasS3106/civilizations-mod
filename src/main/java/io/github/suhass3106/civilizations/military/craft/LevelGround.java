package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public record LevelGround(Level level, double heightOfMissingLand) implements MotionGround {
	private static final int DEEPEST = 10;
	public static Supplier<RailTrack> clientRails = () -> RailTrack.NONE;

	@Override
	public RailTrack rails() {
		if (level instanceof ServerLevel server) {
			return server == server.getServer().overworld()
				? RailTrack.of(CivServer.get(server.getServer()).state().rail) : RailTrack.NONE;
		}
		return clientRails.get();
	}

	@Override
	public double height(double x, double z) {
		return isLoaded(x, z) ? surface(x, z) : heightOfMissingLand;
	}

	@Override
	public double waterDepth(double x, double z) {
		if (!isLoaded(x, z)) {
			return 0;
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(Mth.floor(x), surface(x, z) - 1, Mth.floor(z));
		int depth = 0;
		while (depth < DEEPEST && level.getFluidState(at).is(FluidTags.WATER)) {
			depth++;
			at.move(0, -1, 0);
		}
		return depth;
	}

	@Override
	public boolean ready(int chunkX, int chunkZ) {
		return level.hasChunk(chunkX, chunkZ);
	}

	private boolean isLoaded(double x, double z) {
		return level.hasChunk(SectionPos.blockToSectionCoord(Mth.floor(x)), SectionPos.blockToSectionCoord(Mth.floor(z)));
	}

	private int surface(double x, double z) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
	}
}
