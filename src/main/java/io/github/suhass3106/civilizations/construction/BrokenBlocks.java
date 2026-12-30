package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class BrokenBlocks {
	public static final int MAX_DAILY_LOSS = 5;

	private record DailyKey(UUID player, int villageId, long day) {
	}

	private static final Map<DailyKey, Integer> DAILY_LOSS = new HashMap<>();

	private BrokenBlocks() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SmashedContainers.clear());
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer) {
				SmashedContainers.remember(level, serverPlayer, pos, state);
			}
			return true;
		});
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			if (world instanceof ServerLevel level && player instanceof ServerPlayer serverPlayer
					&& !SmashedContainers.charge(level, serverPlayer, pos)) {
				broken(level, serverPlayer, pos, state);
			}
		});
	}

	public static void broken(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState blockState) {
		if (level != level.getServer().overworld() || isCrop(blockState.getBlock())) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = civ.state();
		Pos target = new Pos(pos.getX(), pos.getY(), pos.getZ());
		Optional<Village> hit = findVillage(state, target);
		if (hit.isEmpty()) {
			return;
		}
		Village village = hit.get();
		Optional<Kingdom> owner = Kingdoms.of(state, village.id);
		if (owner.isEmpty()) {
			return;
		}
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> playerKingdom = Roles.kingdomOf(state, ref);
		if (playerKingdom.isPresent()) {
			if (playerKingdom.get().id == owner.get().id
					|| Wars.atWar(state, playerKingdom.get().id, owner.get().id)
					|| Relations.state(owner.get(), playerKingdom.get()) == RelationState.ALLIANCE) {
				return;
			}
		}
		long day = state.lastTick / Simulation.DAY_TICKS;
		DAILY_LOSS.keySet().removeIf(k -> k.day() < day);
		DailyKey key = new DailyKey(player.getUUID(), village.id, day);
		int lossAmount = Math.abs(CivilizationsMod.CONFIG.reputation.brokenBlock());
		if (lossAmount == 0) {
			return;
		}
		int soFar = DAILY_LOSS.getOrDefault(key, 0);
		if (soFar >= MAX_DAILY_LOSS) {
			return;
		}
		DAILY_LOSS.put(key, soFar + lossAmount);
		ReputationListeners.record(level, player, pos, ReputationEvent.BROKEN_BLOCK, Optional.of(village));
	}

	private static boolean isCrop(Block block) {
		return block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock;
	}

	private static Optional<Village> findVillage(CivWorldState state, Pos pos) {
		for (Village village : state.villages) {
			for (Building building : village.buildings) {
				if (building.footprint().contains(pos)
						|| (Math.abs(pos.x() - building.origin().x()) <= 6
							&& Math.abs(pos.z() - building.origin().z()) <= 6
							&& Math.abs(pos.y() - building.origin().y()) <= 10)) {
					return Optional.of(village);
				}
			}
			if (village.walled) {
				double dist = Math.hypot(pos.x() - village.centre.x(), pos.z() - village.centre.z());
				if (Math.abs(dist - village.buildRadius) <= 4 && Math.abs(pos.y() - village.centre.y()) <= 10) {
					return Optional.of(village);
				}
			}
		}
		return Optional.empty();
	}
}
