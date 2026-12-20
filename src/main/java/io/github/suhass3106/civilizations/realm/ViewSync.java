package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.SeatLocator;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmClose;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmOpen;
import io.github.suhass3106.civilizations.network.RealmPayloads.ReputationView;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.LinkedHashMap;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.RealmViews;
import io.github.suhass3106.civilizations.ui.view.RailLines;
import io.github.suhass3106.civilizations.ui.view.ViewDiff;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ViewSync {
	public static final int INTERVAL_TICKS = 10;
	private static final String ERA = "medieval";

	@FunctionalInterface
	public interface Sender {
		void send(ServerPlayer player, CustomPacketPayload payload);
	}

	private static final class Viewer {
		private final ServerPlayer player;
		private RealmView last;

		private Viewer(ServerPlayer player) {
			this.player = player;
		}
	}

	private final Map<UUID, Viewer> viewers = new HashMap<>();
	private Sender sender = ServerPlayNetworking::send;

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(RealmOpen.TYPE, (payload, context) ->
			CivServer.get(context.server()).viewSync().open(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(RealmClose.TYPE, (payload, context) ->
			CivServer.get(context.server()).viewSync().close(context.player()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			CivServer.get(server).viewSync().close(handler.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % INTERVAL_TICKS == 0) {
				CivServer.get(server).viewSync().sync(server);
			}
		});
	}

	public void sender(Sender replacement) {
		this.sender = replacement;
	}

	public boolean viewing(UUID player) {
		return viewers.containsKey(player);
	}

	public void open(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		CivServer civ = CivServer.get(server);
		Optional<Village> village = ruled(civ, player);
		if (village.isEmpty()) {
			send(player, reputationView(civ, player));
			return;
		}
		Viewer viewer = new Viewer(player);
		viewer.last = view(civ, player, village.get());
		viewers.put(player.getUUID(), viewer);
		sender.send(player, new RealmDelta(true, viewer.last.parts()));
	}

	public void send(ServerPlayer player, CustomPacketPayload payload) {
		sender.send(player, payload);
	}

	private static ReputationView reputationView(CivServer civ, ServerPlayer player) {
		PlayerRef ref = new PlayerRef(player.getUUID());
		Map<String, Integer> amounts = new LinkedHashMap<>();
		amounts.put("trade", civ.reputationAmounts().trade());
		amounts.put("golem_repair", civ.reputationAmounts().golemRepair());
		amounts.put("surface_mob_kill", civ.reputationAmounts().surfaceMobKill());
		int threshold = civ.config().reputationThreshold();
		Optional<Village> nearest = Villages.nearest(civ.state(), Positions.toPos(player.blockPosition()));
		if (nearest.isEmpty()) {
			return new ReputationView(Optional.empty(), 0, threshold, false, false, amounts);
		}
		Village village = nearest.get();
		Optional<Kingdom> kingdom = Kingdoms.of(civ.state(), village.id);
		if (kingdom.isEmpty()) {
			return new ReputationView(Optional.of(village.name), 0, threshold, false, false, amounts);
		}
		Kingdom k = kingdom.get();
		return new ReputationView(Optional.of(village.name), k.reputation.getOrDefault(ref, 0), threshold,
			k.heroes.contains(ref), Reputation.eligible(k, ref, civ.config()), amounts);
	}

	public void close(ServerPlayer player) {
		viewers.remove(player.getUUID());
	}

	public void sync(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		for (Viewer viewer : new ArrayList<>(viewers.values())) {
			Optional<Village> village = ruled(civ, viewer.player);
			if (village.isEmpty()) {
				viewers.remove(viewer.player.getUUID());
				continue;
			}
			RealmView next = view(civ, viewer.player, village.get());
			List<ViewPart> changed = ViewDiff.changed(viewer.last, next);
			viewer.last = next;
			if (!changed.isEmpty()) {
				sender.send(viewer.player, new RealmDelta(false, changed));
			}
		}
	}

	private static Optional<Village> ruled(CivServer civ, ServerPlayer player) {
		return Villages.ruledBy(civ.state(), new PlayerRef(player.getUUID()), Positions.toPos(player.blockPosition()));
	}

	private static RealmView view(CivServer civ, ServerPlayer player, Village village) {
		List<ViewPart.Marker> citizens = new ArrayList<>();
		village.citizens.stream().filter(c -> !c.dead).forEach(c ->
			civ.bodies().body(village.id, c.id).ifPresent(body ->
				citizens.add(new ViewPart.Marker(body.getBlockX(), body.getBlockZ(), c.job))));
		ViewPart.MapPart map = civ.mapTiles().capture(player.level().getServer().overworld(), village);
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		return RealmViews.build(village, ERA, civ.config(), civ.definitions().all(), seatIsBell(civ, village),
			citizens, map, day, RailLines.of(civ.state(), village.id, civ.railSettings()));
	}

	private static boolean seatIsBell(CivServer civ, Village village) {
		return SeatLocator.seat(civ, village).equals(village.centre);
	}
}
