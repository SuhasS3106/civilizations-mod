package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.worldgen.ShapedBeardifier;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
	@Shadow
	@Final
	private DensityFunctions.BeardifierOrMarker beardifier;

	@Inject(method = "computePreliminarySurfaceLevel", at = @At("HEAD"), cancellable = true)
	private void civilizations$useShapedSurface(long key, CallbackInfoReturnable<Integer> callback) {
		if (beardifier instanceof ShapedBeardifier shaped) {
			shaped.column(ColumnPos.getX(key), ColumnPos.getZ(key))
				.ifPresent(column -> callback.setReturnValue(Mth.floor(column.surfaceY())));
		}
	}
}
