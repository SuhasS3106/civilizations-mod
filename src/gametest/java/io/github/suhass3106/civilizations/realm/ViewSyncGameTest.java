package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.MapFocus;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Revolt;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ViewSyncGameTest {
	private static final int VILLAGE_ID = 9100;
	private static final int RIVAL_ID = 9150;
	private static final int RIVAL_DISTANCE = 6000;

	private static Village rule(GameTestHelper context, ServerPlayer player) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		BlockPos centre = context.absolutePos(BlockPos.ZERO);
		Village village = new Village(VILLAGE_ID, "Sync village", new Pos(centre.getX(), centre.getY(), centre.getZ()), 1L);
		village.buildRadius = 8;
		Kingdom kingdom = new Kingdom(VILLAGE_ID);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		kingdom.villageIds.add(village.id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	private static void forget(GameTestHelper context) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> v.id == VILLAGE_ID);
		state.kingdoms.removeIf(kingdom -> kingdom.id == VILLAGE_ID);
		MockPlayers.leaveAll(context.getLevel().getServer());
	}

	private static List<RealmDelta> record(GameTestHelper context) {
		List<RealmDelta> sent = new ArrayList<>();
		CivServer.get(context.getLevel().getServer()).viewSync().sender((player, payload) -> {
			if (payload instanceof RealmDelta delta) {
				sent.add(delta);
			}
		});
		return sent;
	}

	private static void restore(GameTestHelper context, ServerPlayer player) {
		ViewSync sync = CivServer.get(context.getLevel().getServer()).viewSync();
		sync.close(player);
		sync.sender(ServerPlayNetworking::send);
		forget(context);
	}

	private static boolean has(RealmDelta delta, Class<? extends ViewPart> type) {
		return delta.parts().stream().anyMatch(type::isInstance);
	}

	@GameTest(setupTicks = 0)
	public void openSendsSnapshotThenDeltas(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		List<RealmDelta> sent = record(context);
		ViewSync sync = CivServer.get(context.getLevel().getServer()).viewSync();
		try {
			sync.open(player);
			context.assertValueEqual(sent.size(), 1, "messages after open");
			context.assertTrue(sent.get(0).full(), "the first message is a full snapshot");
			context.assertValueEqual(sent.get(0).parts().size(), ViewPart.class.getPermittedSubclasses().length,
				"parts in the snapshot");
			village.treasury.deposit(5);
			sync.sync(context.getLevel().getServer());
			context.assertValueEqual(sent.size(), 2, "messages after a treasury change");
			RealmDelta delta = sent.get(1);
			context.assertTrue(!delta.full(), "the second message is a delta");
			context.assertTrue(has(delta, ViewPart.TreasuryPart.class), "the delta has the treasury");
			context.assertTrue(has(delta, ViewPart.Header.class), "the delta has the header");
			context.assertTrue(!has(delta, ViewPart.CitizensPart.class), "the delta has no citizens");
			context.assertTrue(!has(delta, ViewPart.MapPart.class), "the delta has no map");
			sync.sync(context.getLevel().getServer());
			context.assertValueEqual(sent.size(), 2, "messages after no change");
		} finally {
			restore(context, player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void focusBringsTheSettlementsOfOtherKingdoms(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village own = rule(context, player);
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		Village rival = new Village(RIVAL_ID, "Rival village", own.centre.offset(RIVAL_DISTANCE, 0, 0), 2L);
		Kingdom rivals = new Kingdom(RIVAL_ID);
		rivals.name = "Rivals";
		rivals.villageIds.add(rival.id);
		state.villages.add(rival);
		state.kingdoms.add(rivals);
		List<RealmDelta> sent = record(context);
		ViewSync sync = CivServer.get(context.getLevel().getServer()).viewSync();
		try {
			sync.open(player);
			context.assertTrue(!names(sent.getLast()).contains(rival.name), "a village outside the window is not sent");
			sync.focus(player, new MapFocus(rival.centre.x() >> 4, rival.centre.z() >> 4));
			sync.sync(context.getLevel().getServer());
			context.assertTrue(!names(sent.getLast()).contains(rival.name), "an unexplored village is not sent");
			PlayerRef ref = new PlayerRef(player.getUUID());
			KingdomKnowledge.revealAround(state, ref, rival.centre.x() >> 4, rival.centre.z() >> 4);
			sync.sync(context.getLevel().getServer());
			context.assertTrue(names(sent.getLast()).contains(rival.name), "exploration brings the rival village");
		} finally {
			state.exploredChunks.remove(new PlayerRef(player.getUUID()));
			state.villages.remove(rival);
			state.kingdoms.remove(rivals);
			restore(context, player);
		}
		context.succeed();
	}

	private static List<String> names(RealmDelta delta) {
		return delta.parts().stream().filter(ViewPart.SettlementsPart.class::isInstance)
			.map(ViewPart.SettlementsPart.class::cast).flatMap(part -> part.rows().stream())
			.map(ViewPart.SettlementShape::name).toList();
	}

	@GameTest(setupTicks = 0)
	public void mapNeverLoadsChunks(GameTestHelper context) {
		Village far = new Village(VILLAGE_ID + 1, "Far village", new Pos(2_000_000, 64, 2_000_000), 1L);
		far.buildRadius = 16;
		ViewPart.MapPart map = CivServer.get(context.getLevel().getServer()).mapTiles().capture(context.getLevel(), far);
		for (byte colour : map.colours()) {
			context.assertValueEqual(colour, (byte) 0, "colour of an unloaded column");
		}
		int chunkX = 2_000_000 >> 4;
		context.assertTrue(context.getLevel().getChunkSource().getChunkNow(chunkX, chunkX) == null,
			"the centre chunk is still not loaded");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void closeAndDisconnectForgetTheViewer(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		rule(context, player);
		record(context);
		ViewSync sync = CivServer.get(context.getLevel().getServer()).viewSync();
		try {
			sync.open(player);
			context.assertTrue(sync.viewing(player.getUUID()), "viewing after open");
			sync.close(player);
			context.assertTrue(!sync.viewing(player.getUUID()), "not viewing after close");
			sync.open(player);
			forget(context);
			sync.sync(context.getLevel().getServer());
			context.assertTrue(!sync.viewing(player.getUUID()), "not viewing after the ruler lost the village");
		} finally {
			restore(context, player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void revoltClosesTheScreenAndTellsTheFormerRuler(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		List<CustomPacketPayload> sent = new ArrayList<>();
		civ.viewSync().sender((viewer, payload) -> sent.add(payload));
		try {
			civ.viewSync().open(player);
			Kingdom kingdom = Kingdoms.of(civ.state(), village.id).orElseThrow();
			PlayerRef offline = new PlayerRef(new UUID(0, 9100));
			kingdom.rulers.add(offline);
			Revolt.overthrow(civ.state(), kingdom);
			sent.clear();
			civ.viewSync().sync(server);
			context.assertValueEqual(sent.size(), 1, "messages after the revolt");
			context.assertTrue(sent.getFirst() instanceof ReputationView, "the reputation view replaces the screen");
			Notifications.run(server, List.of(player), 0);
			context.assertValueEqual(kingdom.pendingNotices, List.of(Revolt.crownLostNotice(offline)),
				"notices for offline players stay");
		} finally {
			restore(context, player);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void mapSamplesSurfaceGrassAboveDirt(GameTestHelper context) {
		BlockPos pos = context.absolutePos(new BlockPos(2, 1, 2));
		int topY = Math.max(pos.getY(), context.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()));
		BlockPos dirt = new BlockPos(pos.getX(), topY, pos.getZ());
		context.getLevel().setBlockAndUpdate(dirt, Blocks.DIRT.defaultBlockState());
		context.getLevel().setBlockAndUpdate(dirt.above(), Blocks.GRASS_BLOCK.defaultBlockState());
		context.getLevel().setBlockAndUpdate(dirt.above(2), Blocks.AIR.defaultBlockState());
		Village village = new Village(VILLAGE_ID + 2, "Grass village",
			new Pos(dirt.getX(), dirt.getY() + 1, dirt.getZ()), 1L);
		village.buildRadius = 2;
		ViewPart.MapPart map = new MapTiles().capture(context.getLevel(), village);
		int centre = (map.size() / 2) * map.size() + (map.size() / 2);
		context.assertValueEqual(MapTerrain.kind(map.colours()[centre]), MapTerrain.Kind.GRASS,
			"surface block semantic terrain kind");
		context.succeed();
	}
}
