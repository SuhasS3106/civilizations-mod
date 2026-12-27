package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.network.SquadSeen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.news.SquadSight;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class SquadLooks {
	public static final double DISTANCE = 64;
	private static final int INTERVAL = 10;
	private static final double NARROW = Math.cos(Math.toRadians(5));
	private static final Map<UUID, SquadSeen> SHOWN = new ConcurrentHashMap<>();

	private SquadLooks() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(SquadLooks::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SHOWN.remove(handler.getPlayer().getUUID()));
	}

	private static void tick(MinecraftServer server) {
		if (!TickSlot.SQUAD_LOOKS.isDue(server.getTickCount(), INTERVAL)) {
			return;
		}
		CivWorldState state = CivServer.get(server).state();
		if (state.military.armies.isEmpty() && SHOWN.isEmpty()) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			show(player, seen(state, player));
		}
	}

	private static void show(ServerPlayer player, SquadSeen seen) {
		if (!seen.equals(SHOWN.getOrDefault(player.getUUID(), SquadSeen.NOTHING))
				&& ServerPlayNetworking.canSend(player, SquadSeen.TYPE)) {
			SHOWN.put(player.getUUID(), seen);
			ServerPlayNetworking.send(player, seen);
		}
	}

	public static SquadSeen seen(CivWorldState state, ServerPlayer player) {
		OptionalInt viewer = Kingdoms.ruledBy(state, new PlayerRef(player.getUUID()))
			.map(kingdom -> OptionalInt.of(kingdom.id)).orElse(OptionalInt.empty());
		return lookedAt(player).flatMap(SoldierBody::soldierId)
			.flatMap(id -> SquadSight.of(state, CivilizationsMod.MILITARY.catalog(), viewer, id))
			.map(SquadSeen::of).orElse(SquadSeen.NOTHING);
	}

	private static Optional<SoldierBody> lookedAt(ServerPlayer player) {
		Vec3 eyes = player.getEyePosition();
		Vec3 view = player.getViewVector(1);
		LevelGround ground = new LevelGround(player.level());
		return player.level().getEntitiesOfClass(SoldierBody.class, player.getBoundingBox().inflate(DISTANCE),
				body -> body.isAlive() && body.soldierId().isPresent()).stream()
			.filter(body -> angle(eyes, view, body) >= NARROW)
			.sorted(Comparator.comparingDouble(body -> -angle(eyes, view, body)))
			.filter(body -> ground.free(eyes, body.getEyePosition()))
			.findFirst();
	}

	private static double angle(Vec3 eyes, Vec3 view, SoldierBody body) {
		return body.getBoundingBox().getCenter().subtract(eyes).normalize().dot(view);
	}
}
