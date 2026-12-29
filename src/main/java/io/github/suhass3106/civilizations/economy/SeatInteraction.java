package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.construction.SeatLocator;
import io.github.suhass3106.civilizations.village.Coronation;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

public final class SeatInteraction {
	private SeatInteraction() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register(SeatInteraction::useBlock);
	}

	private static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND
			|| !(player instanceof ServerPlayer serverPlayer)
			|| !(level instanceof ServerLevel serverLevel)
			|| serverPlayer.isSpectator()
			|| level.dimension() != Level.OVERWORLD) {
			return InteractionResult.PASS;
		}
		CivServer civ = CivServer.get(serverLevel.getServer());
		Optional<Village> seat = Villages.allRuledBy(civ.state(), new PlayerRef(player.getUUID()))
			.filter(village -> SeatLocator.seat(serverLevel, village).equals(Positions.toPos(hit.getBlockPos())))
			.findFirst();
		if (seat.isEmpty()) {
			return Coronation.offer(serverPlayer, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		ItemStack held = player.getMainHandItem();
		SeatAction action = SeatAction.of(
			player.isShiftKeyDown(), held.is(CivItems.CROWN), held.is(Items.EMERALD), held.isEmpty());
		Village village = seat.get();
		if (action == SeatAction.NONE) {
			boolean atLectern = level.getBlockState(hit.getBlockPos()).is(Blocks.LECTERN);
			return atLectern && !player.isShiftKeyDown()
				? openRoyalScreen(civ, serverPlayer, village) : InteractionResult.PASS;
		}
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

	private static InteractionResult openRoyalScreen(CivServer civ, ServerPlayer player, Village village) {
		civ.viewSync().select(player, village.id);
		civ.viewSync().open(player);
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
			int before = crownsHeld(player);
			player.getInventory().add(new ItemStack(CivItems.CROWN, size));
			int stored = Math.min(size, Math.max(0, crownsHeld(player) - before));
			if (stored < size) {
				dropAtFeet(player, new ItemStack(CivItems.CROWN, size - stored));
			}
			remaining -= size;
		}
	}

	private static int crownsHeld(ServerPlayer player) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(CivItems.CROWN)) {
				total += stack.getCount();
			}
		}
		return total;
	}
}
