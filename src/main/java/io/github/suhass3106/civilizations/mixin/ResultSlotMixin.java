package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.economy.FlagCrafting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
	@Shadow @Final private CraftingContainer craftSlots;
	@Shadow @Final private Player player;
	@Unique private int civilizations$flagPerSlot;

	@Inject(method = "onTake", at = @At("HEAD"))
	private void civilizations$readFlagCost(Player taker, ItemStack taken, CallbackInfo callback) {
		boolean flag = taken.is(CivItems.FLAG) || ((Slot) (Object) this).getItem().is(CivItems.FLAG);
		civilizations$flagPerSlot = flag && this.player instanceof ServerPlayer serverPlayer
			? FlagCrafting.perSlot(serverPlayer)
			: 0;
	}

	@Inject(method = "onTake", at = @At("TAIL"))
	private void civilizations$chargeEachFlag(Player taker, ItemStack taken, CallbackInfo callback) {
		if (civilizations$flagPerSlot > 0) {
			FlagCrafting.removeFromEach(this.craftSlots, civilizations$flagPerSlot - 1);
		}
	}
}
