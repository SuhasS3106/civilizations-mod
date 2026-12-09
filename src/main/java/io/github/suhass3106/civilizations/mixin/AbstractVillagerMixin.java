package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.village.ReputationListeners;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {
	@Inject(method = "notifyTrade", at = @At("HEAD"))
	private void civilizations$recordTrade(MerchantOffer offer, CallbackInfo callback) {
		if ((Object) this instanceof Villager villager) {
			ReputationListeners.onTrade(villager);
		}
	}
}
