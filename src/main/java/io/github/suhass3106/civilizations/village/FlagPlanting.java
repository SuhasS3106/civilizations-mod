package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.FlagItem;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.kingdom.FlagGround;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.FlagResult;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.LandChange;
import io.github.suhass3106.civilizations.sim.kingdom.LandTaken;
import io.github.suhass3106.civilizations.sim.kingdom.OutpostGround;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
		ServerLifecycleEvents.SERVER_STARTED.register(server ->
			CivServer.get(server).territory().onChange(change -> settle(server, change)));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.FLAG_RESTORE.isDue(server.getTickCount(), RESTORE_INTERVAL_TICKS)) {
				restore(server);
			}
		});
	}

	public static InteractionResult use(ServerPlayer player, BlockPlaceContext context, VillageKind kind) {
		ItemStack flag = context.getItemInHand();
		BlockPos spot = context.getClickedPos();
		if (!context.canPlace() || !player.mayUseItemAt(spot, context.getClickedFace(), flag)
				|| !context.getLevel().isUnobstructed(flagState(kind), spot, CollisionContext.of(player))) {
			return InteractionResult.FAIL;
		}
		return switch (plant(player, spot, flag, kind)) {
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

	private static FlagResult plant(ServerPlayer player, BlockPos spot, ItemStack flag, VillageKind kind) {
		ServerLevel level = player.level();
		Optional<FlagRefusal> badPlace = badPlace(level, Positions.toPos(spot));
		if (badPlace.isPresent()) {
			return new FlagResult.Refused(badPlace.get());
		}
		return Flags.plant(CivServer.get(level.getServer()).state(), order(player, Positions.toPos(spot), flag, kind));
	}

	static Flags.PlantOrder order(ServerPlayer player, Pos spot, ItemStack flag, VillageKind kind) {
		CivServer civ = CivServer.get(player.level().getServer());
		Integer kingdomId = flag.get(FlagItem.FLAG_KINGDOM);
		int perSlot = kingdomId == null
			? civ.kingdomSettings().flagPerSlotKingless() : civ.kingdomSettings().flagPerSlotKing();
		return new Flags.PlantOrder(new PlayerRef(player.getUUID()), kingdomId, spot, null, perSlot,
			player.level().getRandom().nextLong(), kind, kind.centre() == VillageKind.Centre.FLAG
				? civ.config().complex().radius() : civ.config().initialBuildRadius());
	}

	private static void settle(MinecraftServer server, LandChange change) {
		CivServer civ = CivServer.get(server);
		for (LandTaken land : LandTaken.settle(civ.state(), change, Time.day(civ.state().lastTick),
				civ.config().complex().demandDays())) {
			civ.markDirty();
			int villageId = DistrictKey.plantedVillage(land.seatKey());
			civ.state().flags.stream()
				.filter(flag -> flag.villageId() == villageId)
				.flatMap(flag -> flag.planter().stream())
				.flatMap(planter -> Optional.ofNullable(server.getPlayerList().getPlayer(planter.id())).stream())
				.forEach(player -> tell(player, civ, villageId, land));
		}
	}

	private static void tell(ServerPlayer player, CivServer civ, int villageId, LandTaken land) {
		Villages.byId(civ.state(), villageId).ifPresent(village -> player.sendSystemMessage(
			Component.translatable("civilizations.flag.land", village.name, land.chunks())));
		land.lostByKingdom().forEach((id, chunks) -> Kingdoms.byId(civ.state(), id).ifPresent(loser ->
			player.sendSystemMessage(Component.translatable("civilizations.flag.land_taken", loser.name, chunks))));
	}

	static Optional<FlagRefusal> badPlace(ServerLevel level, Pos spot) {
		if (level.dimension() != Level.OVERWORLD) {
			return Optional.of(FlagRefusal.NOT_IN_OVERWORLD);
		}
		if (!LoadedLand.isLoaded(level, spot.x() - FlagGround.RADIUS, spot.z() - FlagGround.RADIUS,
				spot.x() + FlagGround.RADIUS, spot.z() + FlagGround.RADIUS)) {
			return Optional.of(FlagRefusal.NOT_LOADED);
		}
		return FlagGround.refusal(new WorldTerrain(level), spot);
	}

	private static void finish(ServerPlayer player, BlockPos spot, ItemStack flag, int villageId) {
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		Village village = Villages.byId(civ.state(), villageId).orElseThrow();
		BlockState block = flagState(village.kind);
		level.setBlockAndUpdate(spot, block);
		level.playSound(null, spot, block.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
		flag.consume(1, player);
		prepare(level, village);
		civ.markDirty();
		civ.viewSync().sync(level.getServer());
		player.sendOverlayMessage(Component.translatable(
			"civilizations.flag.planted." + village.kind.name().toLowerCase(Locale.ROOT), village.name,
			village.citizens.size()));
	}

	public static void prepare(ServerLevel level, Village village) {
		JobAssigner.assign(village);
		if (village.kind.centre() == VillageKind.Centre.FLAG) {
			TerrainView terrain = new WorldTerrain(level);
			OutpostGround street = OutpostGround.around(terrain, village.centre).getFirst();
			village.backlog.addAll(street.trackWork(terrain));
			village.paths.addAll(street.track());
		}
	}

	private static void restore(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		CivServer civ = CivServer.get(server);
		for (FlagSite site : List.copyOf(civ.state().flags)) {
			Villages.byId(civ.state(), site.villageId())
				.filter(village -> needsFlag(overworld, Positions.toBlockPos(village.centre)))
				.ifPresent(village -> overworld.setBlockAndUpdate(Positions.toBlockPos(village.centre),
					flagState(village.kind)));
		}
	}

	private static boolean needsFlag(ServerLevel level, BlockPos spot) {
		return level.isLoaded(spot)
			&& level.getBlockState(spot).canBeReplaced()
			&& level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP);
	}

	private static BlockState flagState(VillageKind kind) {
		return (kind.centre() == VillageKind.Centre.FLAG ? CivBlocks.MILITARY_FLAG : CivBlocks.SETTLEMENT_FLAG)
			.defaultBlockState();
	}
}
