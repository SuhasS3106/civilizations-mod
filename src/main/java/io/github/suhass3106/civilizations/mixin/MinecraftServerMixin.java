package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	@ModifyExpressionValue(method = "setInitialSpawn", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/biome/Climate$Sampler;findSpawnPosition()Lnet/minecraft/core/BlockPos;"))
	private static BlockPos civilizations$startNearAVillage(BlockPos natural, @Local(argsOnly = true) ServerLevel level) {
		return WorldPlan.of(level).flatMap(world -> world.startNear(natural)).orElse(natural);
	}
}
