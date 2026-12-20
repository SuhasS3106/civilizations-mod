package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.economy.FlagCrafting;
import io.github.suhass3106.civilizations.economy.FlagResultSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin implements FlagResultSlot {
	@Shadow @Final private CraftingContainer craftSlots;
	@Shadow @Final private Player player;
	@Unique private int civilizations$flagPerSlot;
	@Unique private boolean civilizations$pendingFlagTake;

	@Override
	public void civilizations$setPendingFlagTake(boolean pending) {
		this.civilizations$pendingFlagTake = pending;
	}

	@Inject(method = "onTake", at = @At("HEAD"))
	private void civilizations$readFlagCost(Player taker, ItemStack taken, CallbackInfo callback) {
		boolean flag = this.civilizations$pendingFlagTake
			|| taken.is(CivItems.FLAG)
			|| ((Slot) (Object) this).getItem().is(CivItems.FLAG);
		this.civilizations$pendingFlagTake = false;
		this.civilizations$flagPerSlot = flag && this.player instanceof ServerPlayer serverPlayer
			? FlagCrafting.perSlot(serverPlayer)
			: 0;
	}

	@Inject(method = "getRemainingItems", at = @At("HEAD"), cancellable = true)
	private void civilizations$emptyFlagRemainders(CraftingInput input, Level level,
			CallbackInfoReturnable<NonNullList<ItemStack>> callback) {
		if (this.civilizations$flagPerSlot > 0) {
			callback.setReturnValue(NonNullList.withSize(input.size(), ItemStack.EMPTY));
		}
	}

	@Inject(method = "onTake", at = @At("TAIL"))
	private void civilizations$chargeEachFlag(Player taker, ItemStack taken, CallbackInfo callback) {
		if (this.civilizations$flagPerSlot > 0) {
			FlagCrafting.removeFromEach(this.craftSlots, this.civilizations$flagPerSlot - 1);
			this.civilizations$flagPerSlot = 0;
		}
	}
}
