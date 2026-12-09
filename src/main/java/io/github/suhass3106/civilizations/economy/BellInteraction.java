package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.BlockHitResult;

public final class BellInteraction {
	private BellInteraction() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register(BellInteraction::useBlock);
	}

	private static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND
			|| !(player instanceof ServerPlayer serverPlayer)
			|| !(level instanceof ServerLevel serverLevel)
			|| !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof BellBlock)) {
			return InteractionResult.PASS;
		}
		CivServer civ = CivServer.get(serverLevel.getServer());
		Optional<Village> seat = Villages.ruledBy(civ.state(), new PlayerRef(player.getUUID()))
			.filter(village -> village.status == Village.Status.RULED)
			.filter(village -> village.centre.equals(ReputationListeners.toPos(hit.getBlockPos())));
		if (seat.isEmpty()) {
			return InteractionResult.PASS;
		}
		ItemStack held = player.getMainHandItem();
		SeatAction action = SeatAction.of(
			player.isShiftKeyDown(), held.is(CivItems.CROWN), held.is(Items.EMERALD), held.isEmpty());
		if (action == SeatAction.NONE) {
			return InteractionResult.PASS;
		}
		Village village = seat.get();
		switch (action) {
			case DEPOSIT -> village.treasury.deposit(take(held));
			case EXCHANGE -> village.treasury.exchangeEmeralds(take(held), civ.config());
			default -> giveCrowns(serverPlayer, village.treasury.withdrawUpTo(
				SeatAction.withdrawAmount(village.treasury.balance(), civ.withdrawStack())));
		}
		civ.markDirty();
		serverPlayer.sendOverlayMessage(Component.translatable("civilizations.treasury.balance", village.treasury.balance()));
		return InteractionResult.SUCCESS;
	}

	private static int take(ItemStack held) {
		int count = held.getCount();
		held.setCount(0);
		return count;
	}

	private static void dropAtFeet(ServerPlayer player, ItemStack stack) {
		ItemEntity dropped = new ItemEntity(
			player.level(), player.getX(), player.getY(), player.getZ(), stack, 0, 0, 0);
		dropped.setDefaultPickUpDelay();
		player.level().addFreshEntity(dropped);
	}

	static void giveCrowns(ServerPlayer player, long coins) {
		long remaining = coins;
		while (remaining > 0) {
			int size = (int) Math.min(remaining, CivItems.CROWN.getDefaultMaxStackSize());
			ItemStack crowns = new ItemStack(CivItems.CROWN, size);
			player.getInventory().add(crowns);
			if (!crowns.isEmpty()) {
				dropAtFeet(player, crowns);
			}
			remaining -= size;
		}
	}
}
