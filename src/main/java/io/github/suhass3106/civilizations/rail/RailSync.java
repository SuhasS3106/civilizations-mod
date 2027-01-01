package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.network.EdgeView;
import io.github.suhass3106.civilizations.network.RailSyncPayload;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class RailSync {
	public static final int INTERVAL_TICKS = 20;
	public static final double STEP = 16;

	private RailSync() {
	}

	public static void register() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			CivServer.find(server).ifPresent(civ -> ServerPlayNetworking.send(handler.getPlayer(), full(civ.state().rail))));
		ServerTickEvents.END_SERVER_TICK.register(RailSync::tick);
	}

	private static void tick(MinecraftServer server) {
		if (!TickSlot.RAIL_SYNC.isDue(server.getTickCount(), INTERVAL_TICKS)) {
			return;
		}
		CivServer civ = CivServer.get(server);
		RailSyncPayload payload = delta(civ.railSent(), civ.state().rail);
		if (payload.edges().isEmpty() && payload.removed().isEmpty()) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public static boolean changed(EdgeView sent, RailEdge now) {
		EdgeView current = EdgeView.of(now);
		return sent.status() != current.status()
			|| Math.floor(sent.builtDistance() / STEP) != Math.floor(current.builtDistance() / STEP)
			|| finished(sent) != finished(current)
			|| !sent.segments().equals(current.segments())
			|| sent.tracks() != current.tracks()
			|| sent.laying() != current.laying()
			|| !sent.places().equals(current.places())
			|| sent.divided() != current.divided()
			|| !sent.gaps().equals(current.gaps())
			|| !sent.joints().equals(current.joints());
	}

	private static boolean finished(EdgeView view) {
		return view.kind() == EdgeKind.MAIN
			&& (view.status() == EdgeStatus.ACTIVE || view.status() == EdgeStatus.ABANDONED);
	}

	public static RailSyncPayload full(RailNetwork network) {
		return new RailSyncPayload(true, visible(network).stream().map(EdgeView::of).toList(), List.of());
	}

	public static RailSyncPayload delta(Map<Integer, EdgeView> sent, RailNetwork network) {
		List<RailEdge> visible = visible(network);
		List<EdgeView> changedEdges = new ArrayList<>();
		for (RailEdge edge : visible) {
			EdgeView before = sent.get(edge.id);
			if (before == null || changed(before, edge)) {
				EdgeView view = EdgeView.of(edge);
				changedEdges.add(view);
				sent.put(edge.id, view);
			}
		}
		Set<Integer> present = visible.stream().map(e -> e.id).collect(Collectors.toSet());
		List<Integer> removed = sent.keySet().stream().filter(id -> !present.contains(id)).sorted().toList();
		removed.forEach(sent::remove);
		return new RailSyncPayload(false, changedEdges, removed);
	}

	private static List<RailEdge> visible(RailNetwork network) {
		return network.edges.stream().filter(e -> !e.segments.isEmpty()).toList();
	}
}
