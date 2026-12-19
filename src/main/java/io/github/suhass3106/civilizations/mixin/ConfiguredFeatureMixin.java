package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConfiguredFeature.class)
public abstract class ConfiguredFeatureMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void civilizations$keepPadsFree(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
			BlockPos origin, CallbackInfoReturnable<Boolean> callback) {
		if (!(((ConfiguredFeature<?, ?>) (Object) this).feature() instanceof OreFeature)
				&& level instanceof WorldGenRegion region
				&&PlannedLevel.of(region.getLevel().getChunkSource().randomState())
					.filter(planned -> planned.keepsFree(origin.getX(), origin.getY(), origin.getZ()))
					.isPresent()) {
			callback.setReturnValue(false);
		}
	}
}
