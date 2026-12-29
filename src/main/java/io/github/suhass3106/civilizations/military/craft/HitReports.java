package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.network.CraftPayloads.CraftHit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

final class HitReports {
	private static final Map<UUID, CraftHit> OF_THIS_TICK = new HashMap<>();

	private HitReports() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(HitReports::send);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OF_THIS_TICK.clear());
	}

	static void add(Entity attacker, CraftBody body, boolean isDestroyed) {
		if (attacker instanceof ServerPlayer player) {
			OF_THIS_TICK.merge(player.getUUID(), new CraftHit(body.getId(), isDestroyed),
				(old, hit) -> old.isDestroyed() ? old : hit);
		}
	}

	private static void send(MinecraftServer server) {
		OF_THIS_TICK.forEach((id, hit) -> {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null && ServerPlayNetworking.canSend(player, CraftHit.TYPE)) {
				ServerPlayNetworking.send(player, hit);
			}
		});
		OF_THIS_TICK.clear();
	}
}
