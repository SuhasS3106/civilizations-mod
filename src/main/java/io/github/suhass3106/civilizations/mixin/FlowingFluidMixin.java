package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.river.RiverCurrent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
	@ModifyReturnValue(method = "getFlow", at = @At("RETURN"))
	private Vec3 civilizations$riverCurrent(Vec3 flow, @Local(argsOnly = true) BlockGetter level,
			@Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) FluidState fluid) {
		return fluid.is(Fluids.WATER) && flow.lengthSqr() == 0 ? RiverCurrent.at(level, pos) : flow;
	}
}
