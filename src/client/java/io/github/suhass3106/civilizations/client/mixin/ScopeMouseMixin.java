package io.github.suhass3106.civilizations.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.suhass3106.civilizations.client.craft.Binoculars;
import io.github.suhass3106.civilizations.client.craft.PilotSeat;
import io.github.suhass3106.civilizations.client.gun.GunScope;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public class ScopeMouseMixin {
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void civilizations$turnSlowerInScope(LocalPlayer player, double across, double up, Operation<Void> turn) {
		if (PilotSeat.isTaken()) {
			PilotSeat.moveMouse(across, up);
			return;
		}
		turn.call(player, Binoculars.slower(GunScope.slower(across)), Binoculars.slower(GunScope.slower(up)));
	}
}
