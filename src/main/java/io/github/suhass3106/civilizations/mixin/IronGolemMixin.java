package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.village.ReputationListeners;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IronGolem.class)
public abstract class IronGolemMixin {
	@Inject(method = "mobInteract", at = @At("RETURN"))
	private void civilizations$recordRepair(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
		if (callback.getReturnValue().consumesAction() && player instanceof ServerPlayer serverPlayer) {
			ReputationListeners.onGolemRepaired(serverPlayer, (IronGolem) (Object) this);
		}
	}
}
