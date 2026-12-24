package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.river.RiverCurrent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.entity.EntityFluidInteraction$Tracker")
public abstract class FluidTrackerMixin {
	@Shadow
	private Vec3 accumulatedCurrent;
	@Shadow
	private int currentCount;

	@ModifyExpressionValue(method = "applyCurrentTo", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/world/phys/Vec3;normalize()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 civilizations$gentleRiver(Vec3 direction, @Local(argsOnly = true) Entity entity) {
		if (RiverCurrent.at(entity.level(), entity.blockPosition()).lengthSqr() == 0) {
			return direction;
		}
		return direction.scale(Math.min(1, accumulatedCurrent.length() / currentCount));
	}
}
