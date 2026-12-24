package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.train.TrainAnchor;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void civilizations$holdTrainRiders(CallbackInfoReturnable<Boolean> callback) {
		if ((Object) this instanceof ServerPlayer player && player.getVehicle() instanceof TrainAnchor
				&& player.isShiftKeyDown()) {
			CivServer.find(player.level().getServer()).ifPresent(civ ->
				callback.setReturnValue(civ.trainBodies().riders().mayDismount(player, civ)));
		}
	}

	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void civilizations$holdPilots(CallbackInfoReturnable<Boolean> callback) {
		if ((Object) this instanceof ServerPlayer player && player.getVehicle() instanceof CraftBody craft
				&& player.isShiftKeyDown()) {
			callback.setReturnValue(craft.mayLeave());
		}
	}
}
