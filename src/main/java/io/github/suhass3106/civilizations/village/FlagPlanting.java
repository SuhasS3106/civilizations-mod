package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.FlagItem;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.FlagGround;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.FlagResult;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class FlagPlanting {
	private static final int RESTORE_INTERVAL_TICKS = 100;

	private FlagPlanting() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.FLAG_RESTORE.isDue(server.getTickCount(), RESTORE_INTERVAL_TICKS)) {
				restore(server);
			}
		});
	}

	public static InteractionResult use(ServerPlayer player, BlockPlaceContext context) {
		ItemStack flag = context.getItemInHand();
		BlockPos spot = context.getClickedPos();
		if (!context.canPlace() || !player.mayUseItemAt(spot, context.getClickedFace(), flag)
				|| !context.getLevel().isUnobstructed(flagState(), spot, CollisionContext.of(player))) {
			return InteractionResult.FAIL;
		}
		return switch (plant(player, spot, flag)) {
			case FlagResult.Refused refused -> {
				player.sendOverlayMessage(Component.translatable(refused.reason().textKey()));
				yield InteractionResult.FAIL;
			}
			case FlagResult.Planted planted -> {
				finish(player, spot, flag, planted.villageId());
				yield InteractionResult.SUCCESS;
			}
		};
	}

	private static FlagResult plant(ServerPlayer player, BlockPos spot, ItemStack flag) {
		ServerLevel level = player.level();
		Optional<FlagRefusal> badPlace = badPlace(level, Positions.toPos(spot));
		if (badPlace.isPresent()) {
			return new FlagResult.Refused(badPlace.get());
		}
		CivServer civ = CivServer.get(level.getServer());
		Integer kingdomId = flag.get(FlagItem.FLAG_KINGDOM);
		int perSlot = kingdomId == null
			? civ.kingdomSettings().flagPerSlotKingless() : civ.kingdomSettings().flagPerSlotKing();
		return Flags.plant(civ.state(), new Flags.PlantOrder(new PlayerRef(player.getUUID()), kingdomId,
			Positions.toPos(spot), null, perSlot, level.getRandom().nextLong()));
	}

	private static Optional<FlagRefusal> badPlace(ServerLevel level, Pos spot) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.of(FlagRefusal.NOT_IN_OVERWORLD);
		}
		if (!PlacementService.chunksLoaded(level, spot.x() - FlagGround.RADIUS, spot.z() - FlagGround.RADIUS,
				spot.x() + FlagGround.RADIUS, spot.z() + FlagGround.RADIUS)) {
			return Optional.of(FlagRefusal.NOT_LOADED);
		}
		return FlagGround.refusal(new WorldTerrain(level), spot);
	}

	private static void finish(ServerPlayer player, BlockPos spot, ItemStack flag, int villageId) {
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		level.setBlockAndUpdate(spot, flagState());
		level.playSound(null, spot, flagState().getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
		flag.consume(1, player);
		Village village = Villages.byId(civ.state(), villageId).orElseThrow();
		JobAssigner.assign(village);
		civ.markDirty();
		civ.viewSync().sync(level.getServer());
		player.sendOverlayMessage(Component.translatable("civilizations.flag.planted", village.name,
			village.citizens.size()));
	}

	private static void restore(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		CivServer civ = CivServer.get(server);
		for (FlagSite site : List.copyOf(civ.state().flags)) {
			Villages.byId(civ.state(), site.villageId())
				.map(village -> Positions.toBlockPos(village.centre))
				.filter(spot -> needsFlag(overworld, spot))
				.ifPresent(spot -> overworld.setBlockAndUpdate(spot, flagState()));
		}
	}

	private static boolean needsFlag(ServerLevel level, BlockPos spot) {
		return level.isLoaded(spot)
			&& level.getBlockState(spot).canBeReplaced()
			&& level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP);
	}

	private static BlockState flagState() {
		return CivBlocks.SETTLEMENT_FLAG.defaultBlockState();
	}
}
