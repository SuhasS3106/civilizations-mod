package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class WreckDisplay {
	private WreckDisplay() {
	}

	public static void tick(ServerLevel level, CivWorldState state) {
		for (WarRecords.Wreck wreck : state.military.records.wrecks) {
			BlockPos pos = BlockPos.containing(wreck.position().x(), wreck.position().y(), wreck.position().z());
			if (!level.isLoaded(pos)) {
				continue;
			}
			if (level.getBlockState(pos).isAir()) {
				level.setBlockAndUpdate(pos, Blocks.IRON_BLOCK.defaultBlockState());
			}
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
				wreck.position().x(), wreck.position().y() + 1.2, wreck.position().z(), 1, 0.2, 0.2, 0.2, 0.01);
		}
	}
}
