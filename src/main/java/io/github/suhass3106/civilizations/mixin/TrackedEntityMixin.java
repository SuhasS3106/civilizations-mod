package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public class TrackedEntityMixin {
	@WrapOperation(method = "updatePlayer", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerPlayer;position()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 civilizations$trackAroundRemoteEye(ServerPlayer player, Operation<Vec3> original) {
		return RemoteView.eye(player).map(Entity::position).orElseGet(() -> original.call(player));
	}
}
