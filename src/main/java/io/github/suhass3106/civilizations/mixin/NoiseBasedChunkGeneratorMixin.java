package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import io.github.suhass3106.civilizations.worldgen.ShapedBeardifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
	@ModifyArg(method = "createNoiseChunk", index = 2, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;forChunk(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/levelgen/DensityFunctions$BeardifierOrMarker;Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;Lnet/minecraft/world/level/levelgen/Aquifer$FluidPicker;Lnet/minecraft/world/level/levelgen/blending/Blender;)Lnet/minecraft/world/level/levelgen/NoiseChunk;"))
	private DensityFunctions.BeardifierOrMarker civilizations$shapeGround(ChunkAccess chunk, RandomState state,
			DensityFunctions.BeardifierOrMarker structures, NoiseGeneratorSettings settings,
			Aquifer.FluidPicker fluids, Blender blender) {
		return PlannedLevel.of(state)
			.flatMap(planned -> planned.shape(chunk.getPos()))
			.<DensityFunctions.BeardifierOrMarker>map(shape -> new ShapedBeardifier(structures, shape, chunk.getPos()))
			.orElse(structures);
	}

	@ModifyExpressionValue(method = "doCreateBiomes", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/levelgen/BelowZeroRetrogen;getBiomeResolver(Lnet/minecraft/world/level/biome/BiomeResolver;Lnet/minecraft/world/level/chunk/ChunkAccess;)Lnet/minecraft/world/level/biome/BiomeResolver;"))
	private BiomeResolver civilizations$keepSurfaceBiomes(BiomeResolver natural,
			@Local(argsOnly = true) RandomState state, @Local(argsOnly = true) ChunkAccess chunk) {
		return PlannedLevel.of(state).map(planned -> planned.surfaceBiomes(chunk.getPos(), natural)).orElse(natural);
	}

	@Inject(method = "applyCarvers", at = @At("HEAD"), cancellable = true)
	private void civilizations$keepCarversOffPads(WorldGenRegion region, long seed, RandomState state,
			BiomeManager biomes, StructureManager structures, ChunkAccess chunk, CallbackInfo callback) {
		if (PlannedLevel.of(state).filter(planned -> planned.touchesPlan(chunk.getPos())).isPresent()) {
			callback.cancel();
		}
	}
}
