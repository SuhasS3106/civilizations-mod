package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.construction.ExecutionBudget;
import io.github.suhass3106.civilizations.sim.construction.ExecutionBudget.ExecutionSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

public final class NearPacer {
	private static final int PARTICLES = 6;
	private static final double SPREAD = 0.25;

	private NearPacer() {
	}

	public static int items(int backlog, boolean playerNear, int builders, long tick, ExecutionSettings settings) {
		return ExecutionBudget.itemsThisTick(backlog, playerNear, builders, tick, settings);
	}

	public static void show(ServerLevel level, BlockPos pos, BlockState shown, boolean placing) {
		SoundEvent sound = placing ? shown.getSoundType().getPlaceSound() : shown.getSoundType().getBreakSound();
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, shown), pos.getX() + 0.5, pos.getY() + 0.5,
			pos.getZ() + 0.5, PARTICLES, SPREAD, SPREAD, SPREAD, 0.0);
	}
}
