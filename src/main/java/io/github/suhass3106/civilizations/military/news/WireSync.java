package io.github.suhass3106.civilizations.military.news;

import io.github.suhass3106.civilizations.network.TelegraphWires;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class WireSync {
	private static final double REACH = 192;
	private static final Map<ServerPlayer, TelegraphWires> SENT = new WeakHashMap<>();

	private WireSync() {
	}

	public static void send(ServerLevel level, List<WireSpan> spans) {
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			TelegraphWires wires = player.level() == level ? near(player, spans) : TelegraphWires.NONE;
			if (ServerPlayNetworking.canSend(player, TelegraphWires.TYPE)
					&& !wires.equals(SENT.getOrDefault(player, TelegraphWires.NONE))) {
				SENT.put(player, wires);
				ServerPlayNetworking.send(player, wires);
			}
		}
	}

	private static TelegraphWires near(ServerPlayer player, List<WireSpan> spans) {
		return new TelegraphWires(spans.stream().filter(span -> span.isNear(player.position(), REACH)).toList());
	}
}
