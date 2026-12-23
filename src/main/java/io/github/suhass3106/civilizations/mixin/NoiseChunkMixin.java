package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.sim.world.GroundShape;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import io.github.suhass3106.civilizations.worldgen.ShapedBeardifier;
import io.github.suhass3106.civilizations.worldgen.SurfaceLevels;
import java.util.Optional;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
	@Shadow
	@Final
	private DensityFunctions.BeardifierOrMarker beardifier;

	@Shadow
	@Final
	private Blender blender;
	@Unique
	private @Nullable SurfaceLevels civilizations$surfaceLevels;

	@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/levelgen/RandomState;router()Lnet/minecraft/world/level/levelgen/NoiseRouter;"))
	private NoiseRouter civilizations$shareSurfaceLevels(NoiseRouter router, @Local(argsOnly = true) RandomState state) {
		if (blender.isEmpty()) {
			civilizations$surfaceLevels = PlannedLevel.of(state).map(PlannedLevel::surfaceLevels).orElse(null);
		}
		return router;
	}

	@WrapMethod(method = "computePreliminarySurfaceLevel")
	private int civilizations$useShapedSurface(long key, Operation<Integer> natural) {
		int x = ColumnPos.getX(key);
		int z = ColumnPos.getZ(key);
		if (beardifier instanceof ShapedBeardifier shaped) {
			Optional<GroundShape.Column> column = shaped.column(x, z);
			if (column.isPresent()) {
				return column.get().preliminaryY();
			}
		}
		return civilizations$surfaceLevels == null ? natural.call(key)
			: civilizations$surfaceLevels.at(x, z, () -> natural.call(key));
	}
}
