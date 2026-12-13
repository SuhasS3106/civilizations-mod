package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class ContainerWatcher {
	private static final Map<UUID, Target> TARGETS = new ConcurrentHashMap<>();
	private static final Map<UUID, Opened> OPENED = new ConcurrentHashMap<>();

	private record Target(ResourceKey<Level> dimension, BlockPos pos, int tick) {
	}

	private record Opened(int menuId, ResourceKey<Level> dimension, BlockPos pos, int itemCount, int carriedItems) {
	}

	private ContainerWatcher() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register(ContainerWatcher::useBlock);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(handler.getPlayer()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> clear());
	}

	public static void clear() {
		TARGETS.clear();
		OPENED.clear();
	}

	public static void onDisconnect(ServerPlayer player) {
		onMenuClosed(player);
		forget(player.getUUID());
	}

	public static void forget(UUID player) {
		TARGETS.remove(player);
		OPENED.remove(player);
	}

	public static void onMenuOpened(ServerPlayer player) {
		OPENED.remove(player.getUUID());
		Target target = TARGETS.remove(player.getUUID());
		ServerLevel level = player.level();
		if (target == null || target.tick() != level.getServer().getTickCount() || target.dimension() != level.dimension()) {
			return;
		}
		int count = itemCount(level, target.pos());
		if (count >= 0 && menuShows(player, level, target.pos())) {
			OPENED.put(player.getUUID(),
				new Opened(player.containerMenu.containerId, target.dimension(), target.pos(), count, carriedItems(player)));
		}
	}

	public static void onMenuClosed(ServerPlayer player) {
		Opened opened = OPENED.remove(player.getUUID());
		ServerLevel level = player.level();
		if (opened == null || opened.menuId() != player.containerMenu.containerId || opened.dimension() != level.dimension()) {
			return;
		}
		int now = itemCount(level, opened.pos());
		if (now >= 0 && now < opened.itemCount() && carriedItems(player) > opened.carriedItems()) {
			ReputationListeners.record(level, player, opened.pos(), ReputationEvent.TAKE_FROM_CONTAINER);
		}
	}

	private static int carriedItems(ServerPlayer player) {
		int total = player.containerMenu.getCarried().getCount();
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			total += player.getInventory().getItem(slot).getCount();
		}
		return total;
	}

	private static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
			if (itemCount(level, hit.getBlockPos()) >= 0) {
				TARGETS.put(serverPlayer.getUUID(), new Target(level.dimension(), hit.getBlockPos(), serverLevel.getServer().getTickCount()));
			} else {
				TARGETS.remove(serverPlayer.getUUID());
			}
		}
		return InteractionResult.PASS;
	}

	private static boolean menuShows(ServerPlayer player, Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof Container blockEntity)) {
			return false;
		}
		for (Slot slot : player.containerMenu.slots) {
			Container container = slot.container;
			if (container == blockEntity
				|| container instanceof CompoundContainer compound && compound.contains(blockEntity)) {
				return true;
			}
		}
		return false;
	}

	private static int itemCount(Level level, BlockPos pos) {
		Container container = containerAt(level, pos);
		if (container == null) {
			return -1;
		}
		int total = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			total += container.getItem(slot).getCount();
		}
		return total;
	}

	private static Container containerAt(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock chest) {
			return ChestBlock.getContainer(chest, state, level, pos, true);
		}
		return level.getBlockEntity(pos) instanceof Container container ? container : null;
	}
}
