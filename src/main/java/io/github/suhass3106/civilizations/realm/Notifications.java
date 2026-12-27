package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.BuildingToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.HintToast;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Revolt;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.research.ResearchEvent;
import io.github.suhass3106.civilizations.sim.research.ResearchNotices;
import io.github.suhass3106.civilizations.ui.view.BuildingChanges;
import io.github.suhass3106.civilizations.ui.view.Hints;
import io.github.suhass3106.civilizations.village.SleepRules;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class Notifications {
	public static final int INTERVAL_TICKS = 20;
	public static final long HINT_GAP_TICKS = 600;
	private static final long TICKS_IN_A_MINUTE = 1200;

	private static final Map<Integer, Map<Integer, BuildingChanges.Seen>> SNAPSHOTS = new HashMap<>();
	private static final Map<UUID, Long> LAST_HINT = new HashMap<>();

	private Notifications() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.NOTIFICATIONS.isDue(server.getTickCount(), INTERVAL_TICKS)) {
				run(server, server.getPlayerList().getPlayers(), server.getTickCount());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
	}

	public static void tellRulers(MinecraftServer server, CivWorldState state, int villageId, Component message) {
		Kingdoms.of(state, villageId).stream()
			.flatMap(k -> Members.players(state, k).stream())
			.map(member -> server.getPlayerList().getPlayer(member.id()))
			.filter(Objects::nonNull)
			.forEach(player -> player.sendSystemMessage(message));
	}

	public static void reset() {
		SNAPSHOTS.clear();
		LAST_HINT.clear();
	}

	public static void run(MinecraftServer server, Collection<ServerPlayer> players, long now) {
		CivServer civ = CivServer.get(server);
		players.forEach(player -> tellLostCrowns(civ, player));
		civ.state().kingdoms.forEach(kingdom -> tellResearch(civ, kingdom, membersOf(civ, kingdom, players)));
		players.forEach(player -> tellNews(civ, player));
		players.forEach(SleepRules::wake);
		SNAPSHOTS.keySet().removeIf(id -> Villages.byId(civ.state(), id).isEmpty());
		LAST_HINT.values().removeIf(last -> now - last >= HINT_GAP_TICKS);
		for (Village village : civ.state().villages) {
			if (!Kingdoms.playerRules(civ.state(), village)) {
				continue;
			}
			Map<Integer, BuildingChanges.Seen> before = SNAPSHOTS.get(village.id);
			List<ServerPlayer> readers = Kingdoms.of(civ.state(), village.id)
				.filter(kingdom -> kingdom.villageIds.getFirst() == village.id)
				.map(kingdom -> membersOf(civ, kingdom, players)).orElse(List.of());
			if (before != null && !readers.isEmpty()) {
				for (BuildingChanges.Change change : BuildingChanges.between(before, village.buildings)) {
					BuildingToast toast = new BuildingToast(change.definitionId(), change.level(),
						change.kind().name().toLowerCase(Locale.ROOT));
					readers.forEach(reader -> civ.viewSync().send(reader, toast));
				}
			}
			SNAPSHOTS.put(village.id, BuildingChanges.snapshot(village.buildings));
			readers.forEach(reader -> hint(civ, reader, village, now));
		}
	}

	private static List<ServerPlayer> membersOf(CivServer civ, Kingdom kingdom, Collection<ServerPlayer> players) {
		return players.stream()
			.filter(player -> Members.isMember(civ.state(), kingdom.id, new PlayerRef(player.getUUID()))).toList();
	}

	private static void tellResearch(CivServer civ, Kingdom kingdom, List<ServerPlayer> readers) {
		if (readers.isEmpty()) {
			return;
		}
		for (ResearchEvent event : ResearchNotices.take(kingdom.id, kingdom.pendingNotices)) {
			String names = event.kind() == ResearchEvent.Kind.NEW_ERA ? "civilizations.era." : "civilizations.topic.";
			Component message = Component.translatable(
				"civilizations.message.research." + event.kind().name().toLowerCase(Locale.ROOT),
				Component.translatable(names + event.topicId()));
			readers.forEach(reader -> reader.sendSystemMessage(message));
			civ.markDirty();
		}
	}

	private static void tellNews(CivServer civ, ServerPlayer player) {
		PlayerRef reader = new PlayerRef(player.getUUID());
		for (Kingdom kingdom : civ.state().kingdoms) {
			for (NewsNotice news : NewsNotice.take(reader, kingdom.pendingNotices)) {
				List<Object> words = new ArrayList<>(news.words());
				words.add(Math.max(0, civ.state().lastTick - news.tick()) / TICKS_IN_A_MINUTE);
				player.sendSystemMessage(
					Component.translatable("civilizations.message.news." + news.event(), words.toArray()));
				civ.markDirty();
			}
		}
	}

	private static void tellLostCrowns(CivServer civ, ServerPlayer player) {
		String notice = Revolt.crownLostNotice(new PlayerRef(player.getUUID()));
		for (Kingdom kingdom : civ.state().kingdoms) {
			if (kingdom.pendingNotices.remove(notice)) {
				player.sendSystemMessage(Component.translatable("civilizations.message.crown_lost", kingdom.name));
				civ.markDirty();
			}
		}
	}

	private static void hint(CivServer civ, ServerPlayer player, Village village, long now) {
		Long last = LAST_HINT.get(player.getUUID());
		if (last != null && now - last < HINT_GAP_TICKS) {
			return;
		}
		Hints.next(village, HintsSeen.of(player)).ifPresent(id -> {
			civ.viewSync().send(player, new HintToast(id));
			HintsSeen.add(player, id);
			LAST_HINT.put(player.getUUID(), now);
		});
	}
}
