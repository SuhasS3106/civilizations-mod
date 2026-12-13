package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.BuildingToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.HintToast;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class NotificationsGameTest {
	private static final int VILLAGE_ID = 9400;

	private static Village rule(GameTestHelper context, ServerPlayer player) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		Village village = new Village(VILLAGE_ID, "Toast village", new Pos(base.getX(), base.getY(), base.getZ()), 1L);
		village.status = Village.Status.RULED;
		Kingdom kingdom = new Kingdom(VILLAGE_ID);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		kingdom.villageIds.add(village.id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	private static List<CustomPacketPayload> record(GameTestHelper context) {
		List<CustomPacketPayload> sent = new ArrayList<>();
		CivServer.get(context.getLevel().getServer()).viewSync().sender((p, payload) -> sent.add(payload));
		return sent;
	}

	private static void forget(GameTestHelper context) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> v.id == VILLAGE_ID);
		state.kingdoms.removeIf(k -> k.villageIds.contains(VILLAGE_ID));
		CivServer.get(context.getLevel().getServer()).viewSync().sender(ServerPlayNetworking::send);
		Notifications.reset();
	}

	private static Building building(Village village, String id, int level) {
		return new Building(village.newId(), id, level, new Pos(1, 64, 1), 0, Set.of(), false, 0, 0);
	}

	private static long toasts(List<CustomPacketPayload> sent) {
		return sent.stream().filter(BuildingToast.class::isInstance).count();
	}

	@GameTest(setupTicks = 0)
	public void crowningSendsNoBuildingToasts(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		MinecraftServer server = context.getLevel().getServer();
		Notifications.reset();
		Village village = rule(context, player);
		List<CustomPacketPayload> sent = record(context);
		try {
			village.buildings.add(building(village, Building.HOUSE, 1));
			village.buildings.add(building(village, Building.HOUSE, 1));
			village.buildings.add(building(village, Building.WHEAT_FIELD, 1));
			Notifications.run(server, List.of(player), 0);
			Notifications.run(server, List.of(player), 20);
			context.assertValueEqual(toasts(sent), 0L, "toasts after the first sight");
			village.buildings.add(building(village, Building.HOUSE, 1));
			Notifications.run(server, List.of(player), 40);
			context.assertValueEqual(toasts(sent), 1L, "toasts after one new building");
			BuildingToast toast = (BuildingToast) sent.stream().filter(BuildingToast.class::isInstance).findFirst().get();
			context.assertValueEqual(toast.kind(), "finished", "toast kind");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void upgradeAndDemolitionToasts(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		MinecraftServer server = context.getLevel().getServer();
		Notifications.reset();
		Village village = rule(context, player);
		List<CustomPacketPayload> sent = record(context);
		try {
			Building house = building(village, Building.HOUSE, 1);
			Building hall = building(village, Building.TOWN_HALL, 1);
			village.buildings.add(house);
			village.buildings.add(hall);
			Notifications.run(server, List.of(player), 0);
			village.buildings.remove(house);
			village.buildings.remove(hall);
			village.buildings.add(new Building(hall.id(), Building.TOWN_HALL, 2, hall.origin(), 0, Set.of(), false, 0, 0));
			Notifications.run(server, List.of(player), 20);
			List<String> kinds = sent.stream().filter(BuildingToast.class::isInstance)
				.map(p -> ((BuildingToast) p).kind()).toList();
			context.assertValueEqual(kinds.size(), 2, "toasts");
			context.assertTrue(kinds.contains("demolished") && kinds.contains("upgraded"), "kinds " + kinds);
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void hintIsSentOnce(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		MinecraftServer server = context.getLevel().getServer();
		Notifications.reset();
		Village village = rule(context, player);
		List<CustomPacketPayload> sent = record(context);
		try {
			Notifications.run(server, List.of(player), 1000);
			Notifications.run(server, List.of(player), 1020);
			List<String> hints = sent.stream().filter(HintToast.class::isInstance)
				.map(p -> ((HintToast) p).hintId()).toList();
			context.assertValueEqual(hints, List.of("open_screen"), "hints after 20 ticks");
			Notifications.run(server, List.of(player), 1000 + Notifications.HINT_GAP_TICKS);
			hints = sent.stream().filter(HintToast.class::isInstance).map(p -> ((HintToast) p).hintId()).toList();
			context.assertValueEqual(hints, List.of("open_screen", "build_town_hall"), "hints after the gap");
			context.assertTrue(HintsSeen.of(player).contains("build_town_hall"), "the hint is stored");
			context.assertTrue(village.status == Village.Status.RULED, "village still ruled");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void hintsSurviveDeath(GameTestHelper context) {
		ServerPlayer old = context.makeMockServerPlayerInLevel();
		HintsSeen.add(old, "open_screen");
		ServerPlayer respawned = context.makeMockServerPlayerInLevel();
		respawned.restoreFrom(old, false);
		context.assertTrue(HintsSeen.of(respawned).contains("open_screen"), "seen hints after respawn");
		context.succeed();
	}
}
