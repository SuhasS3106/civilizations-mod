package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.military.portal.GuardedPortals;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockMixin {
	@ModifyExpressionValue(method = "onPlace", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/portal/PortalShape;findEmptyPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"))
	private Optional<PortalShape> civilizations$askThePortalGuard(Optional<PortalShape> shape,
			@Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
		return shape.isPresent() && level instanceof ServerLevel server && !GuardedPortals.mayLight(server, pos)
			? Optional.empty() : shape;
	}
}
