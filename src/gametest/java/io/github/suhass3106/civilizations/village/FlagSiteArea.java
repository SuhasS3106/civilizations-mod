package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.FlagItem;
import io.github.suhass3106.civilizations.construction.BlockApplier;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class FlagSiteArea {
	private static final int FAR_AWAY = 60_000;
	private static final int SPACING = 3_000;
	private static final int LOADED_CHUNKS = 6;
	private static final int HOME_DISTANCE = 1_000;

	final ServerLevel level;
	final CivServer civ;
	final ServerPlayer player;
	final BlockPos spot;
	private final Map<BlockPos, BlockState> changed = new HashMap<>();
	private final int place;
	private int homeId;

	FlagSiteArea(GameTestHelper context, int place) {
		this.place = place;
		level = context.getLevel().getServer().overworld();
		civ = CivServer.get(level.getServer());
		int x = FAR_AWAY + place * SPACING;
		force(x, true);
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, FAR_AWAY);
		spot = new BlockPos(x, y, FAR_AWAY);
		player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(x + 2.5, y, FAR_AWAY + 0.5);
		TestCleanup.onFinish(context, () -> close(x));
	}

	private void force(int x, boolean loaded) {
		for (int cx = -LOADED_CHUNKS; cx <= LOADED_CHUNKS; cx++) {
			for (int cz = -LOADED_CHUNKS; cz <= LOADED_CHUNKS; cz++) {
				level.setChunkForced((x >> 4) + cx, (FAR_AWAY >> 4) + cz, loaded);
				if (loaded) {
					level.getChunk((x >> 4) + cx, (FAR_AWAY >> 4) + cz);
				}
			}
		}
	}

	private void close(int x) {
		CivWorldState state = civ.state();
		List<Integer> ids = settlements().stream().map(v -> v.id).toList();
		state.villages.removeIf(v -> ids.contains(v.id));
		state.flags.removeIf(f -> ids.contains(f.villageId()));
		state.kingdoms.removeIf(k -> k.villageIds.stream().anyMatch(ids::contains));
		civ.roads().clear();
		level.setBlockAndUpdate(spot, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		changed.forEach(level::setBlockAndUpdate);
		MockPlayers.leave(level.getServer(), player);
		force(x, false);
	}

	List<Village> settlements() {
		return civ.state().villages.stream()
			.filter(v -> v.id == homeId || v.centre.horizontalDistance(Positions.toPos(spot)) < SPACING / 2.0)
			.toList();
	}

	List<Village> planted() {
		return settlements().stream().filter(v -> v.id != homeId).toList();
	}

	Kingdom home(PlayerRef ruler, int adults) {
		homeId = Kingdoms.nextVillageId(civ.state());
		Village home = new Village(homeId, "Flag home " + place,
			new Pos(spot.getX() + HOME_DISTANCE, spot.getY(), spot.getZ()), 1L);
		for (int i = 0; i < adults; i++) {
			home.citizens.add(new Citizen(home.newId(), "Adult " + i, false, false));
		}
		return TestKingdoms.ruled(civ.state(), home, ruler);
	}

	PlayerRef ref() {
		return new PlayerRef(player.getUUID());
	}

	void set(BlockPos pos, Block block) {
		changed.putIfAbsent(pos, level.getBlockState(pos));
		level.setBlockAndUpdate(pos, block.defaultBlockState());
	}

	void apply(Village village, WorkItem item) {
		BlockPos pos = Positions.toBlockPos(item.pos());
		changed.putIfAbsent(pos, level.getBlockState(pos));
		BlockApplier.apply(level, Optional.of(village), item, false);
	}

	ItemStack use(Integer kingdomId) {
		return use(kingdomId, spot.below(), Direction.UP);
	}

	ItemStack use(Integer kingdomId, BlockPos clicked, Direction face) {
		return use(FlagItem.stack(CivItems.FLAG, kingdomId), clicked, face);
	}

	ItemStack useMilitaryFlag() {
		return use(new ItemStack(CivItems.MILITARY_FLAG), spot.below(), Direction.UP);
	}

	private ItemStack use(ItemStack flag, BlockPos clicked, Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, flag);
		player.gameMode.useItemOn(player, player.level(), flag, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(clicked), face, clicked, false));
		return player.getMainHandItem();
	}

	boolean flagStands() {
		return level.getBlockState(spot).is(CivBlocks.SETTLEMENT_FLAG);
	}
}
