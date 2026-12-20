package io.github.suhass3106.civilizations.village;

import com.mojang.authlib.GameProfile;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationConfirm;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;

public final class RaidGameTest {
	private static final BlockPos BELL = new BlockPos(2, 1, 2);
	private static final int RAID_VILLAGE_ID = 9410;
	private static final int REPLACED_VILLAGE_ID = 9420;
	private static final int WON_CAPITAL_ID = 9430;
	private static final int WON_SECOND_ID = 9431;

	private static void setupDifficulty(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		MinecraftServer server = level.getServer();
		Difficulty previous = server.getWorldData().getDifficulty();
		Boolean previousRaids = level.getGameRules().get(GameRules.RAIDS);
		server.setDifficulty(Difficulty.NORMAL, true);
		level.getGameRules().set(GameRules.RAIDS, true, server);
		TestCleanup.onFinish(context, () -> {
			server.setDifficulty(previous, true);
			level.getGameRules().set(GameRules.RAIDS, previousRaids, server);
		});
	}

	private static Village village(GameTestHelper context, int id) {
		context.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
		context.setBlock(new BlockPos(3, 0, 2), Blocks.STONE);
		context.setBlock(BELL, Blocks.BELL);
		BlockPos bell = context.absolutePos(BELL);
		Village village = new Village(id, "Raid town", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		village.buildRadius = 40;
		village.citizens.add(new Citizen(village.newId(), "Alda", false, false));
		CivServer civ = CivServer.get(context.getLevel().getServer());
		TestKingdoms.npc(civ.state(), village);
		TestCleanup.onFinish(context, () -> {
			Raid raid = context.getLevel().getRaidAt(bell);
			if (raid != null) {
				raid.stop();
			}
			TestKingdoms.remove(civ.state(), village);
		});
		return village;
	}

	private static ServerPlayer playerAt(GameTestHelper context, int dx, int dz) {
		ServerLevel level = context.getLevel();
		MinecraftServer server = level.getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(
			new GameProfile(UUID.randomUUID(), "raid-test"), false);
		ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		BlockPos pos = context.absolutePos(new BlockPos(dx, 1, dz));
		player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 0, 0, false);
		TestCleanup.onFinish(context, () -> server.getPlayerList().remove(player));
		return player;
	}

	private static boolean bellOccupied(ServerLevel level, BlockPos bell) {
		return level.getPoiManager()
			.getInRange(type -> type.is(PoiTypes.MEETING), bell, 1, PoiManager.Occupancy.IS_OCCUPIED)
			.anyMatch(record -> record.getPos().equals(bell));
	}

	@GameTest(environment = "civilizations:raids", setupTicks = 0, maxTicks = 1000)
	public void raidStartsInAGeneratedSettlement(GameTestHelper context) {
		AtomicReference<BlockPos> bellRef = new AtomicReference<>();
		AtomicReference<ServerPlayer> playerRef = new AtomicReference<>();
		context.startSequence()
			.thenExecute(() -> {
				setupDifficulty(context);
				village(context, RAID_VILLAGE_ID);
				bellRef.set(context.absolutePos(BELL));
				ServerPlayer player = playerAt(context, 3, 2);
				player.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 2400));
				playerRef.set(player);
			})
			.thenWaitUntil(() -> {
				playerRef.get().doTick();
				context.assertTrue(context.getLevel().getRaidAt(bellRef.get()) != null,
					"raid starts near generated settlement bell");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:replaced_bell", setupTicks = 0, maxTicks = 400)
	public void replacedBellIsOccupied(GameTestHelper context) {
		AtomicReference<BlockPos> bellRef = new AtomicReference<>();
		context.startSequence()
			.thenExecute(() -> {
				village(context, REPLACED_VILLAGE_ID);
				bellRef.set(context.absolutePos(BELL));
			})
			.thenWaitUntil(() -> context.assertTrue(bellOccupied(context.getLevel(), bellRef.get()),
				"initial bell is occupied"))
			.thenExecute(() -> context.setBlock(BELL, Blocks.AIR))
			.thenIdle(2)
			.thenExecute(() -> {
				context.assertTrue(!bellOccupied(context.getLevel(), bellRef.get()), "broken bell clears POI");
				context.setBlock(BELL, Blocks.BELL);
			})
			.thenWaitUntil(() -> context.assertTrue(bellOccupied(context.getLevel(), bellRef.get())
				&& context.getLevel().isVillage(bellRef.get()), "replaced bell is occupied"))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:won_raid", setupTicks = 0, maxTicks = 100)
	public void wonRaidGivesTheCrown(GameTestHelper context) {
		setupDifficulty(context);
		Village capital = village(context, WON_CAPITAL_ID);
		CivServer civ = CivServer.get(context.getLevel().getServer());
		CivWorldState state = civ.state();
		Kingdom kingdom = Kingdoms.of(state, capital.id).orElseThrow();
		Village second = new Village(WON_SECOND_ID, "Second town", new Pos(400, 65, 0), 2L);
		state.villages.add(second);
		Kingdoms.addVillage(state, kingdom, second);
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(state, second));
		ServerPlayer player = playerAt(context, 3, 2);
		player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1200));
		RaidOutcomes.victory(context.getLevel(), context.absolutePos(BELL));
		context.assertTrue(kingdom.heroes.contains(new PlayerRef(player.getUUID())), "raid victory marks hero");
		context.assertTrue(Coronation.offer(player, context.absolutePos(BELL)), "bell offers the crown");
		CoronationResult result = Coronation.confirm(player, new CoronationConfirm(capital.id));
		context.assertTrue(result.ok(), "coronation succeeds: " + result.message());
		context.assertTrue(Kingdoms.playerRules(state, capital), "player rules capital");
		context.assertTrue(Kingdoms.playerRules(state, second), "player rules all settlements");
		context.succeed();
	}
}
