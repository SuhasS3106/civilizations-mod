package io.github.suhass3106.civilizations.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.client.craft.PilotSeat;
import io.github.suhass3106.civilizations.client.gun.GunAim;
import io.github.suhass3106.civilizations.client.gun.GunScope;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class GunHandMixin {
	@Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
	private void civilizations$hideHandsInScope(CallbackInfo info) {
		if (GunScope.isShown(Minecraft.getInstance()) || PilotSeat.isTaken()) {
			info.cancel();
		}
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
	private void civilizations$bringGunToTheEye(AbstractClientPlayer player, float partialTick, float pitch,
			InteractionHand hand, float attack, ItemStack stack, float lowered, PoseStack pose, SubmitNodeCollector collector,
			int light, CallbackInfo info) {
		if (hand == InteractionHand.MAIN_HAND && stack.getItem() instanceof GunItem) {
			GunAim.moveToEye(pose, stack, player.getMainArm(), partialTick);
		}
	}
}
