package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.Pos;
import net.minecraft.core.BlockPos;

public final class Positions {
	private Positions() {
	}

	public static Pos toPos(BlockPos pos) {
		return new Pos(pos.getX(), pos.getY(), pos.getZ());
	}

	public static BlockPos toBlockPos(Pos pos) {
		return new BlockPos(pos.x(), pos.y(), pos.z());
	}
}
