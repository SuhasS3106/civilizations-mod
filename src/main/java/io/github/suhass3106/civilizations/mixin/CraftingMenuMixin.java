package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.economy.FlagCrafting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {
	@Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
	private static void civilizations$offerFlag(AbstractContainerMenu menu, ServerLevel level, Player player,
			CraftingContainer grid, ResultContainer result, RecipeHolder<CraftingRecipe> recipe, CallbackInfo callback) {
		if (player instanceof ServerPlayer serverPlayer) {
			FlagCrafting.offer(menu, serverPlayer, grid, result, CivItems.FLAG);
		}
	}
}
