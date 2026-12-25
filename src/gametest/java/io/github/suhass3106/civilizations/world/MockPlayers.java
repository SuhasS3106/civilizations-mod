package io.github.suhass3106.civilizations.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class MockPlayers {
	private static final List<ServerPlayer> MADE = new ArrayList<>();

	private MockPlayers() {
	}

	@SuppressWarnings("removal")
	public static ServerPlayer make(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		MADE.add(player);
		return player;
	}

	public static void leave(MinecraftServer server, ServerPlayer player) {
		if (MADE.remove(player)) {
			server.getPlayerList().remove(player);
		}
	}

	public static void leaveAll(MinecraftServer server) {
		for (ServerPlayer player : MADE) {
			server.getPlayerList().remove(player);
		}
		MADE.clear();
	}
}
