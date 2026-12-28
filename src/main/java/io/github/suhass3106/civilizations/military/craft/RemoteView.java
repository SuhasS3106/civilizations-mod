package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RemotePayloads.RemoteEnd;
import io.github.suhass3106.civilizations.network.RemotePayloads.RemoteLeave;
import io.github.suhass3106.civilizations.network.RemotePayloads.RemoteStart;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

public final class RemoteView {
	private static final int BODY_TICKET_RADIUS = 2;
	private static final int LEAVE_RATE = 5;

	public enum End {
		KEY,
		DAMAGE,
		SIGNAL,
		CHARGE,
		DESTROYED,
		LEFT
	}

	private static final class Session {
		private final Entity eye;
		private final ChunkPos bodyChunk;
		private final ServerLevel level;
		private int ticksLeft;
		private final boolean discardEye;

		private Session(Entity eye, ChunkPos bodyChunk, ServerLevel level, int ticksLeft, boolean discardEye) {
			this.eye = eye;
			this.bodyChunk = bodyChunk;
			this.level = level;
			this.ticksLeft = ticksLeft;
			this.discardEye = discardEye;
		}
	}

	private static final PayloadGuard GUARD = new PayloadGuard(LEAVE_RATE);
	private static final Map<UUID, Session> SESSIONS = new HashMap<>();

	private RemoteView() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(RemoteLeave.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (GUARD.allowRate(player.getUUID(), System.currentTimeMillis())) {
				end(player, End.KEY);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(RemoteView::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> end(handler.getPlayer(), End.LEFT));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
			if (entity instanceof ServerPlayer player && damageTaken > 0 && isOn(player)) {
				end(player, End.DAMAGE);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player && isOn(player)) {
				end(player, End.DAMAGE);
			}
		});
	}

	public static boolean start(ServerPlayer player, Entity eye) {
		return startTimed(player, eye, -1, false);
	}

	public static boolean startTimed(ServerPlayer player, Entity eye, int ticks, boolean discardEye) {
		if (player == null || eye == null || eye.isRemoved() || player.isRemoved() || !player.isAlive()
				|| eye.level() != player.level()) {
			return false;
		}
		if (isOn(player)) {
			end(player, End.LEFT);
		}
		ServerLevel level = player.level();
		ChunkPos bodyChunk = player.chunkPosition();
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, bodyChunk, BODY_TICKET_RADIUS);
		SESSIONS.put(player.getUUID(), new Session(eye, bodyChunk, level, ticks, discardEye));
		level.getChunkSource().chunkMap.move(player);
		if (ServerPlayNetworking.canSend(player, RemoteStart.TYPE)) {
			ServerPlayNetworking.send(player, new RemoteStart(eye.getId()));
		}
		return true;
	}

	public static void end(ServerPlayer player, End why) {
		if (player == null) {
			return;
		}
		Session removed = SESSIONS.remove(player.getUUID());
		if (removed == null) {
			return;
		}
		removed.level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, removed.bodyChunk, BODY_TICKET_RADIUS);
		if (removed.discardEye && !removed.eye.isRemoved()) {
			removed.eye.discard();
		}
		if (!player.isRemoved()) {
			player.level().getChunkSource().chunkMap.move(player);
			if (ServerPlayNetworking.canSend(player, RemoteEnd.TYPE)) {
				ServerPlayNetworking.send(player, new RemoteEnd(why));
			}
		}
	}

	public static Optional<Entity> eye(ServerPlayer player) {
		if (player == null) {
			return Optional.empty();
		}
		Session session = SESSIONS.get(player.getUUID());
		if (session == null || session.eye.isRemoved() || session.eye.level() != player.level()) {
			return Optional.empty();
		}
		return Optional.of(session.eye);
	}

	public static boolean isOn(ServerPlayer player) {
		return eye(player).isPresent();
	}

	private static void tick(MinecraftServer server) {
		if (SESSIONS.isEmpty()) {
			return;
		}
		for (UUID id : List.copyOf(SESSIONS.keySet())) {
			Session session = SESSIONS.get(id);
			if (session == null) {
				continue;
			}
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null || player.isRemoved() || !player.isAlive()) {
				SESSIONS.remove(id);
				session.level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, session.bodyChunk,
					BODY_TICKET_RADIUS);
				if (session.discardEye && !session.eye.isRemoved()) {
					session.eye.discard();
				}
				continue;
			}
			if (player.level() != session.level) {
				end(player, End.LEFT);
				continue;
			}
			if (session.eye.isRemoved() || session.eye.level() != player.level()) {
				end(player, End.DESTROYED);
				continue;
			}
			if (session.ticksLeft > 0) {
				session.ticksLeft--;
				if (session.ticksLeft == 0) {
					end(player, End.KEY);
					continue;
				}
			}
			session.level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, session.bodyChunk,
				BODY_TICKET_RADIUS);
			player.level().getChunkSource().chunkMap.move(player);
		}
	}
}
