package io.github.suhass3106.chunkprofiler;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;

final class FlightPhase implements Phase {
	private static final int VIEW = 10;
	private static final int STEP = 8;
	private static final int STEPS = 8;
	private static final int FLIGHT_Y = 200;

	private final String name;
	private final int x;
	private final int z;
	private ServerPlayer player;
	private int step;

	FlightPhase(String name, int x, int z) {
		this.name = name;
		this.x = x;
		this.z = z;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public int chunks() {
		return (2 * VIEW + 1) * (2 * VIEW + 1 + (STEPS - 1) * STEP);
	}

	@Override
	public void begin(MinecraftServer server) {
		ClientInformation client = new ClientInformation("en_us", VIEW + 2, ChatVisiblity.FULL, true, 0,
			HumanoidArm.RIGHT, false, false, ParticleStatus.ALL);
		CommonListenerCookie cookie =
			new CommonListenerCookie(new GameProfile(UUID.randomUUID(), "chunk-profiler"), 0, client, false);
		player = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setInvulnerable(true);
		player.setNoGravity(true);
		move();
	}

	@Override
	public boolean advance(MinecraftServer server) {
		if (!surrounded(server.overworld().getChunkSource())) {
			return false;
		}
		step++;
		if (step == STEPS) {
			return true;
		}
		move();
		return false;
	}

	private void move() {
		player.teleportTo(x + step * STEP * 16 + 8.5, FLIGHT_Y, z + 8.5);
		player.level().getChunkSource().move(player);
	}

	private boolean surrounded(ServerChunkCache source) {
		int centreX = player.chunkPosition().x();
		int centreZ = player.chunkPosition().z();
		for (int chunkX = centreX - VIEW; chunkX <= centreX + VIEW; chunkX++) {
			for (int chunkZ = centreZ - VIEW; chunkZ <= centreZ + VIEW; chunkZ++) {
				if (source.getChunkNow(chunkX, chunkZ) == null) {
					return false;
				}
			}
		}
		return true;
	}

	@Override
	public void end(MinecraftServer server) {
		server.getPlayerList().remove(player);
	}
}
