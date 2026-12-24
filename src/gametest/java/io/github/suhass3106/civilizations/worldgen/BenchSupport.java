package io.github.suhass3106.civilizations.worldgen;

import com.mojang.authlib.GameProfile;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

final class BenchSupport {
	private static final int CELL_RADIUS = 4;

	private BenchSupport() {
	}

	static int kingdoms(ServerLevel level) {
		return CivServer.get(level.getServer()).state().kingdoms.size();
	}

	static void foundKingdoms(ServerLevel level, int target) {
		foundKingdoms(level, CivServer.get(level.getServer()).state(), target);
	}

	static void foundKingdoms(ServerLevel level, CivWorldState state, int target) {
		CivServer civ = CivServer.get(level.getServer());
		WorldPlan world = WorldPlan.of(level).orElseThrow();
		for (int cx = -CELL_RADIUS; cx <= CELL_RADIUS && state.kingdoms.size() < target; cx++) {
			for (int cz = -CELL_RADIUS; cz <= CELL_RADIUS && state.kingdoms.size() < target; cz++) {
				List<SettlementSite> sites = world.sites().inCell(cx, cz);
				if (sites.isEmpty()) {
					continue;
				}
				List<SettlementPlan> plans = sites.stream().map(s -> world.settlement(s.key())).toList();
				Founding.found(state, plans, world.shapes(),
					plot -> civ.definitions().get(plot.definitionId()).flatMap(d -> d.level(plot.level())).orElseThrow(),
					civ.config());
			}
		}
	}

	static ServerPlayer player(ServerLevel level, double x, double y, double z, ChannelHandler... handlers) {
		CommonListenerCookie cookie =
			CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bench-player"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		EmbeddedChannel channel = new EmbeddedChannel(connection);
		for (ChannelHandler handler : handlers) {
			channel.pipeline().addFirst(handler);
		}
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setInvulnerable(true);
		player.teleportTo(x, y, z);
		level.getChunkSource().move(player);
		return player;
	}
}
