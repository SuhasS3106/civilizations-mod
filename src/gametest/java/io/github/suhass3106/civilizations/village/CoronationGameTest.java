package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationConfirm;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationOffer;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CoronationGameTest {
	private static final BlockPos BELL = new BlockPos(2, 1, 2);
	private static final BlockPos PLAYER_SPOT = new BlockPos(2, 1, 4);
	private static final int VILLAGE_ID = 9300;
	private static final int OTHER_ID = 9301;

	private static ServerPlayer player(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(context.absolutePos(PLAYER_SPOT)));
		return player;
	}

	private static Village unclaimed(GameTestHelper context, ServerPlayer player, int reputation) {
		context.setBlock(BELL, Blocks.BELL);
		BlockPos bell = context.absolutePos(BELL);
		Village village = new Village(VILLAGE_ID, "Crown village", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		village.reputation.put(new PlayerRef(player.getUUID()), reputation);
		CivServer.get(context.getLevel().getServer()).state().villages.add(village);
		return village;
	}

	private static void forget(GameTestHelper context) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> v.id == VILLAGE_ID || v.id == OTHER_ID);
		state.kingdoms.removeIf(k -> k.villageIds.contains(VILLAGE_ID) || k.villageIds.contains(OTHER_ID));
		CivServer.get(context.getLevel().getServer()).viewSync().sender(ServerPlayNetworking::send);
		MockPlayers.leaveAll(context.getLevel().getServer());
	}

	private static List<CustomPacketPayload> record(GameTestHelper context) {
		List<CustomPacketPayload> sent = new ArrayList<>();
		CivServer.get(context.getLevel().getServer()).viewSync().sender((p, payload) -> sent.add(payload));
		return sent;
	}

	private static InteractionResult useBell(GameTestHelper context, ServerPlayer player) {
		BlockPos bell = context.absolutePos(BELL);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(bell), Direction.UP, bell, false);
		return UseBlockCallback.EVENT.invoker().interact(player, context.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	private static long offers(List<CustomPacketPayload> sent) {
		return sent.stream().filter(CoronationOffer.class::isInstance).count();
	}

	@GameTest(setupTicks = 0)
	public void eligibleBellUseOffersTheCrown(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = unclaimed(context, player, 100);
		List<CustomPacketPayload> sent = record(context);
		try {
			context.assertTrue(useBell(context, player) == InteractionResult.SUCCESS, "the bell use succeeds");
			context.assertValueEqual(offers(sent), 1L, "offers sent");
			context.assertValueEqual(((CoronationOffer) sent.get(0)).villageId(), village.id, "offered village");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void ineligibleBellUseRings(GameTestHelper context) {
		ServerPlayer player = player(context);
		unclaimed(context, player, 0);
		List<CustomPacketPayload> sent = record(context);
		try {
			context.assertTrue(useBell(context, player) == InteractionResult.PASS, "the bell rings");
			context.assertValueEqual(offers(sent), 0L, "offers sent");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void confirmCrownsAndConverts(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = unclaimed(context, player, 100);
		record(context);
		try {
			EntityTypes.VILLAGER.spawn(context.getLevel(), context.absolutePos(new BlockPos(3, 1, 3)),
				EntitySpawnReason.COMMAND);
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(result.ok(), "the crowning succeeds: " + result.message());
			context.assertTrue(village.status == Village.Status.RULED, "the village is ruled");
			context.assertTrue(!village.citizens.isEmpty(), "the villager became a citizen");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void confirmAfterReputationDropIsRefused(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = unclaimed(context, player, 100);
		List<CustomPacketPayload> sent = record(context);
		try {
			Villager villager = EntityTypes.VILLAGER.spawn(context.getLevel(),
				context.absolutePos(new BlockPos(3, 1, 3)), EntitySpawnReason.COMMAND);
			useBell(context, player);
			context.assertValueEqual(offers(sent), 1L, "offers sent");
			village.reputation.put(new PlayerRef(player.getUUID()), 0);
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(!result.ok(), "the confirm is refused");
			context.assertTrue(village.status == Village.Status.UNCLAIMED, "the village is not ruled");
			context.assertTrue(village.citizens.isEmpty(), "no citizen record");
			context.assertTrue(villager != null && villager.isAlive() && villager.getType() == EntityTypes.VILLAGER,
				"the villager is unchanged");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void confirmFromFarIsRefused(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = unclaimed(context, player, 100);
		record(context);
		try {
			player.setPos(player.getX() + 100, player.getY(), player.getZ());
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(!result.ok(), "the confirm is refused");
			context.assertValueEqual(result.message(), "civilizations.message.too_far", "reason");
			context.assertTrue(village.status == Village.Status.UNCLAIMED, "the village is not ruled");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void confirmWhileRulingAnotherIsRefused(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = unclaimed(context, player, 100);
		record(context);
		try {
			CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
			Village other = new Village(OTHER_ID, "Other village", new Pos(0, 64, 0), 2L);
			other.status = Village.Status.RULED;
			Kingdom kingdom = new Kingdom(OTHER_ID);
			kingdom.rulers.add(new PlayerRef(player.getUUID()));
			kingdom.villageIds.add(other.id);
			state.villages.add(other);
			state.kingdoms.add(kingdom);
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(!result.ok(), "the confirm is refused");
			context.assertTrue(village.status == Village.Status.UNCLAIMED, "the village is not ruled");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void reputationViewForNearestVillage(GameTestHelper context) {
		ServerPlayer player = player(context);
		unclaimed(context, player, 40);
		List<CustomPacketPayload> sent = record(context);
		try {
			CivServer.get(context.getLevel().getServer()).viewSync().open(player);
			context.assertValueEqual(sent.size(), 1, "messages after open");
			ReputationView view = (ReputationView) sent.get(0);
			context.assertValueEqual(view.reputation(), 40, "reputation");
			context.assertValueEqual(view.threshold(), 100, "threshold");
			context.assertTrue(!view.eligible(), "not eligible");
			context.assertValueEqual(view.amounts().size(), 3, "gain amounts");
		} finally {
			forget(context);
		}
		context.succeed();
	}
}
