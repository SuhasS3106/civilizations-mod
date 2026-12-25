package io.github.suhass3106.civilizations.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.suhass3106.civilizations.military.portal.GuardedPortals;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
	@WrapMethod(method = "useItemOn")
	private InteractionResult civilizations$rememberWhoLightsAFire(ServerPlayer player, Level level, ItemStack item,
			InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
		return GuardedPortals.lightingBy(player, () -> original.call(player, level, item, hand, hit));
	}
}
