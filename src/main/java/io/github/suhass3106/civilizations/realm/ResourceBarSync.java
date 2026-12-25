package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.ResourceBar;
import io.github.suhass3106.civilizations.ui.view.ResourceTally;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ResourceBarSync {
	private static final int INTERVAL_TICKS = 10;
	private static final Map<UUID, Optional<ResourceTally>> SENT = new HashMap<>();

	private ResourceBarSync() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL_TICKS == 0) {
				sync(server);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SENT.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SENT.clear());
	}

	private static void sync(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!ServerPlayNetworking.canSend(player, ResourceBar.TYPE)) {
				continue;
			}
			Optional<ResourceTally> tally = tally(civ, player);
			if (!tally.equals(SENT.put(player.getUUID(), tally))) {
				ServerPlayNetworking.send(player, new ResourceBar(tally));
			}
		}
	}

	public static Optional<ResourceTally> tally(CivServer civ, ServerPlayer player) {
		return civ.viewSync().villageFor(civ, player)
			.map(village -> ViewSync.known(civ, player, village))
			.map(village -> ResourceTally.of(village, civ.config()));
	}
}
