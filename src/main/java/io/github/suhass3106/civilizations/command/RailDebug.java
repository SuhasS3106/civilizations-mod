package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.network.RailDebugPayload;
import io.github.suhass3106.civilizations.network.RailDebugPayload.Label;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailNodeLabel;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class RailDebug {
	private static final int PERIOD_TICKS = 10;
	private static final double SHOW_RANGE = 192;
	private static final int PILLAR_HEIGHT = 12;
	private static final int ARROW_LENGTH = 12;
	private static final float PARTICLE_SCALE = 2.0F;
	private static final int[] COLOURS = {
		0xE53935, 0x1E88E5, 0x43A047, 0xFDD835, 0x8E24AA, 0x00ACC1, 0xFB8C00, 0xFFFFFF
	};
	private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();

	private RailDebug() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(RailDebug::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			WATCHERS.remove(handler.getPlayer().getUUID()));
	}

	public static boolean toggle(ServerPlayer player) {
		if (WATCHERS.add(player.getUUID())) {
			return true;
		}
		WATCHERS.remove(player.getUUID());
		ServerPlayNetworking.send(player, RailDebugPayload.off());
		return false;
	}

	private static void tick(MinecraftServer server) {
		if (WATCHERS.isEmpty() || server.getTickCount() % PERIOD_TICKS != 0) {
			return;
		}
		List<RailNode> nodes = List.copyOf(CivServer.get(server).state().rail.nodes);
		for (UUID id : WATCHERS) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null) {
				WATCHERS.remove(id);
			} else if (player.level().dimension() == Level.OVERWORLD) {
				show(player, nodes);
			}
		}
	}

	private static void show(ServerPlayer player, List<RailNode> nodes) {
		double x = player.getX();
		double z = player.getZ();
		List<Label> labels = new ArrayList<>();
		for (RailNode node : nodes) {
			if (RailNodeLabel.distance(node, x, z) <= SHOW_RANGE) {
				draw(player, node);
				labels.add(new Label(node.position().x() + 0.5, node.position().y() + PILLAR_HEIGHT + 1,
					node.position().z() + 0.5, RailNodeLabel.title(node), colour(node)));
			}
		}
		ServerPlayNetworking.send(player, new RailDebugPayload(true, labels));
		RailNodeLabel.nearest(nodes, x, z).ifPresent(node ->
			player.sendOverlayMessage(Component.literal(RailNodeLabel.describe(node, x, z))));
	}

	private static int colour(RailNode node) {
		return COLOURS[node.id() % COLOURS.length];
	}

	private static void draw(ServerPlayer player, RailNode node) {
		ServerLevel level = player.level();
		DustParticleOptions dust = new DustParticleOptions(colour(node), PARTICLE_SCALE);
		double x = node.position().x() + 0.5;
		double y = node.position().y() + 0.5;
		double z = node.position().z() + 0.5;
		for (int up = 0; up <= PILLAR_HEIGHT; up++) {
			level.sendParticles(player, dust, true, true, x, y + up, z, 1, 0, 0, 0, 0);
		}
		for (int along = 1; along <= ARROW_LENGTH; along++) {
			level.sendParticles(player, dust, true, true, x + node.outward().dx() * along, y + 1,
				z + node.outward().dz() * along, 1, 0, 0, 0, 0);
		}
	}
}
