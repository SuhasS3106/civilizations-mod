package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.worldgen.GeneratorSampler;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
	@Shadow
	@Final
	private ServerLevel level;
	@Shadow
	@Final
	private RandomState randomState;

	@Shadow
	protected abstract ChunkGenerator generator();

	@Inject(method = "<init>", at = @At("TAIL"))
	private void civilizations$planOverworld(CallbackInfo callback) {
		if (level.dimension() == Level.OVERWORLD && generator() instanceof NoiseBasedChunkGenerator noise) {
			GeneratorSampler sampler = new GeneratorSampler(noise, level, randomState);
			new PlannedLevel(WorldPlan.create(level, sampler), sampler).attach(randomState);
		}
	}
}
