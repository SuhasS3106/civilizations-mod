package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationConfirm;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationOffer;
import io.github.suhass3106.civilizations.network.RealmPayloads.CoronationResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestKingdoms;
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

	private static CivWorldState state(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).state();
	}

	private static Village npcVillage(GameTestHelper context, ServerPlayer player, int reputation) {
		context.setBlock(BELL, Blocks.BELL);
		BlockPos bell = context.absolutePos(BELL);
		Village village = new Village(VILLAGE_ID, "Crown village", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		Kingdom kingdom = TestKingdoms.npc(state(context), village);
		kingdom.reputation.put(new PlayerRef(player.getUUID()), reputation);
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
		Village village = npcVillage(context, player, 100);
		List<CustomPacketPayload> sent = record(context);
		try {
			context.assertTrue(useBell(context, player) == InteractionResult.SUCCESS, "the bell use succeeds");
			context.assertValueEqual(offers(sent), 1L, "offers sent");
			CoronationOffer offer = (CoronationOffer) sent.get(0);
			context.assertValueEqual(offer.villageId(), village.id, "offered village");
			context.assertValueEqual(offer.name(), Kingdoms.of(state(context), village.id).orElseThrow().name,
				"offered kingdom name");
			context.assertValueEqual(offer.settlements(), 1, "offered settlement count");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void ineligibleBellUseRings(GameTestHelper context) {
		ServerPlayer player = player(context);
		npcVillage(context, player, 0);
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
	public void confirmChangesOnlyTheKing(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = npcVillage(context, player, 100);
		village.citizens.add(new Citizen(village.newId(), "Ann", false, false));
		record(context);
		try {
			Kingdom kingdom = Kingdoms.of(state(context), village.id).orElseThrow();
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(result.ok(), "the crowning succeeds: " + result.message());
			context.assertValueEqual(kingdom.rulers, List.of(new PlayerRef(player.getUUID())), "rulers");
			context.assertTrue(Kingdoms.of(state(context), village.id).orElseThrow() == kingdom, "the same kingdom");
			context.assertValueEqual(village.citizens.size(), 1, "citizens");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void confirmAfterReputationDropIsRefused(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = npcVillage(context, player, 100);
		List<CustomPacketPayload> sent = record(context);
		try {
			Villager villager = EntityTypes.VILLAGER.spawn(context.getLevel(),
				context.absolutePos(new BlockPos(3, 1, 3)), EntitySpawnReason.COMMAND);
			useBell(context, player);
			context.assertValueEqual(offers(sent), 1L, "offers sent");
			Kingdoms.of(state(context), village.id).orElseThrow().reputation.put(new PlayerRef(player.getUUID()), 0);
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(!result.ok(), "the confirm is refused");
			context.assertTrue(!Kingdoms.playerRules(state(context), village), "the village has no player king");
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
		Village village = npcVillage(context, player, 100);
		record(context);
		try {
			player.setPos(player.getX() + 100, player.getY(), player.getZ());
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(!result.ok(), "the confirm is refused");
			context.assertValueEqual(result.message(), "civilizations.message.too_far", "reason");
			context.assertTrue(!Kingdoms.playerRules(state(context), village), "the village has no player king");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void confirmWhileRulingAnotherIsRefused(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = npcVillage(context, player, 100);
		record(context);
		try {
			CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
			Village other = new Village(OTHER_ID, "Other village", new Pos(0, 64, 0), 2L);
			Kingdom kingdom = new Kingdom(OTHER_ID);
			kingdom.rulers.add(new PlayerRef(player.getUUID()));
			kingdom.villageIds.add(other.id);
			state.villages.add(other);
			state.kingdoms.add(kingdom);
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(village.id));
			context.assertTrue(!result.ok(), "the confirm is refused");
			context.assertTrue(!Kingdoms.playerRules(state(context), village), "the village has no player king");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void reputationViewForNearestVillage(GameTestHelper context) {
		ServerPlayer player = player(context);
		npcVillage(context, player, 40);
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

	@GameTest(setupTicks = 0)
	public void crownAtAnyBell(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village capital = new Village(VILLAGE_ID, "Capital", new Pos(0, 64, 0), 1L);
		Kingdom kingdom = TestKingdoms.npc(state(context), capital);
		context.setBlock(BELL, Blocks.BELL);
		BlockPos bell = context.absolutePos(BELL);
		Village outpost = new Village(OTHER_ID, "Outpost", new Pos(bell.getX(), bell.getY(), bell.getZ()), 2L);
		state(context).villages.add(outpost);
		Kingdoms.addVillage(state(context), kingdom, outpost);
		kingdom.heroes.add(new PlayerRef(player.getUUID()));
		List<CustomPacketPayload> sent = record(context);
		try {
			context.assertTrue(useBell(context, player) == InteractionResult.SUCCESS, "outpost bell offers crown");
			context.assertValueEqual(offers(sent), 1L, "offers sent");
			CoronationOffer offer = (CoronationOffer) sent.get(0);
			context.assertValueEqual(offer.name(), kingdom.name, "kingdom name");
			context.assertValueEqual(offer.settlements(), 2, "settlement count");
			CoronationResult result = Coronation.confirm(player, new CoronationConfirm(outpost.id));
			context.assertTrue(result.ok(), "confirm at outpost bell succeeds: " + result.message());
			context.assertTrue(Kingdoms.playerRules(state(context), capital), "player rules capital");
			context.assertTrue(Kingdoms.playerRules(state(context), outpost), "player rules outpost");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void secondHeroIsRefused(GameTestHelper context) {
		ServerPlayer first = player(context);
		Village village = npcVillage(context, first, 100);
		ServerPlayer second = MockPlayers.make(context);
		second.setGameMode(GameType.SURVIVAL);
		second.setPos(Vec3.atBottomCenterOf(context.absolutePos(PLAYER_SPOT)));
		Kingdom kingdom = Kingdoms.of(state(context), village.id).orElseThrow();
		kingdom.heroes.add(new PlayerRef(first.getUUID()));
		kingdom.heroes.add(new PlayerRef(second.getUUID()));
		List<CustomPacketPayload> sent = record(context);
		try {
			context.assertTrue(Coronation.confirm(first, new CoronationConfirm(village.id)).ok(), "first hero crowned");
			context.assertTrue(useBell(context, second) == InteractionResult.PASS, "second hero gets no offer");
			context.assertValueEqual(offers(sent), 0L, "no offer sent to second hero");
			CoronationResult refused = Coronation.confirm(second, new CoronationConfirm(village.id));
			context.assertTrue(!refused.ok(), "second hero confirm is refused");
			context.assertValueEqual(kingdom.rulers, List.of(new PlayerRef(first.getUUID())), "only first ruler");
		} finally {
			forget(context);
		}
		context.succeed();
	}
}
