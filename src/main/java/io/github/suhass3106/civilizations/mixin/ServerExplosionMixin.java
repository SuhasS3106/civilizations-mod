package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@ModifyExpressionValue(method = "getSeenPercent", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
	private static AABB civilizations$exposeSleeperAtStandingHeight(AABB box, @Local(argsOnly = true) Entity entity) {
		if (entity instanceof CitizenEntity citizen && citizen.isSleeping()) {
			return citizen.getDimensions(Pose.STANDING).makeBoundingBox(citizen.position());
		}
		return box;
	}
}
