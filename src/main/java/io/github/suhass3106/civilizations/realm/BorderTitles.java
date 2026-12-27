package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class BorderTitles {
	public static final int INTERVAL_TICKS = 10;
	public static final int SETTLE_TICKS = 20;
	public static final String WILDERNESS = "";

	public record Announcement(String holderKey, String titleKey, String argument) {
	}

	public static final class Tracker {
		private String shown = WILDERNESS;
		private String candidate;
		private long candidateSince;

		public Optional<Announcement> update(long tick, String holderKey, String label) {
			if (holderKey.equals(shown)) {
				candidate = null;
				return Optional.empty();
			}
			if (!holderKey.equals(candidate)) {
				candidate = holderKey;
				candidateSince = tick;
				return Optional.empty();
			}
			if (tick - candidateSince < SETTLE_TICKS) {
				return Optional.empty();
			}
			shown = holderKey;
			candidate = null;
			if (holderKey.equals(WILDERNESS)) {
				return Optional.of(new Announcement(WILDERNESS, "civilizations.territory.wilderness", ""));
			}
			return Optional.of(new Announcement(holderKey, "civilizations.territory.kingdom", label));
		}
	}

	private static final Map<UUID, Tracker> TRACKERS = new HashMap<>();

	private BorderTitles() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(BorderTitles::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			TRACKERS.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TRACKERS.clear());
	}

	public static void tick(MinecraftServer server) {
		if (!TickSlot.BORDER_TITLES.isDue(server.getTickCount(), INTERVAL_TICKS)) {
			return;
		}
		ServerLevel overworld = server.overworld();
		CivServer civ = CivServer.get(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level().dimension() == Level.OVERWORLD) {
				checkPlayer(civ, overworld, player);
			}
		}
	}

	private static void checkPlayer(CivServer civ, ServerLevel overworld, ServerPlayer player) {
		int cx = player.blockPosition().getX() >> 4;
		int cz = player.blockPosition().getZ() >> 4;
		PlayerRef ref = new PlayerRef(player.getUUID());
		if (KingdomKnowledge.revealAround(civ.state(), ref, cx, cz)) {
			civ.markDirty();
		}
		boolean known = civ.territory().isCached(cx, cz);
		Optional<Territory.District> district = civ.territory().at(civ, overworld, cx, cz);
		if (!known) {
			return;
		}
		String holderKey = WILDERNESS;
		String label = "";
		if (district.isPresent()) {
			if (KingdomKnowledge.markExplored(civ.state(), ref, district.get().key())) {
				civ.markDirty();
			}
			if (!civ.territory().holderReady(civ, overworld, district.get().key())) {
				return;
			}
			Optional<Territory.Holder> holder = civ.territory().holder(civ, overworld, district.get().key());
			if (holder.isPresent()) {
				Territory.Holder h = holder.get();
				holderKey = h.kingdomId() != null ? "k:" + h.kingdomId() : "c:" + h.siteCell();
				label = h.name();
			}
		}
		Tracker tracker = TRACKERS.computeIfAbsent(player.getUUID(), ignored -> new Tracker());
		tracker.update(overworld.getGameTime(), holderKey, label).ifPresent(announcement -> {
			if (player.connection != null) {
				Component title = announcement.titleKey().equals("civilizations.territory.wilderness")
					? Component.translatable(announcement.titleKey())
					: Component.translatable(announcement.titleKey(), announcement.argument());
				player.connection.send(new ClientboundSetTitleTextPacket(title));
			}
		});
	}
}
