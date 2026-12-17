package io.github.suhass3106.civilizations.rail;

import com.mojang.logging.LogUtils;
import io.github.suhass3106.civilizations.realm.Notifications;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.plan.FitOutcome;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import io.github.suhass3106.civilizations.sim.rail.plan.RailSplineFitter;
import io.github.suhass3106.civilizations.sim.rail.plan.RouteSearch;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchLimits;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult;
import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import io.github.suhass3106.civilizations.sim.rail.plan.Waypoint;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

public final class RailRoutePlanner {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int EXPIRY_CHECK_TICKS = 100;

	private RailRoutePlanner() {
	}

	private record Outcome(FitResult fit, String failure) {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(RailRoutePlanner::resume);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EXPIRY_CHECK_TICKS == 0) {
				expireQuotes(server);
			}
		});
	}

	public static void expireQuotes(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		CivWorldState state = civ.state();
		List<RailEdge> expired = RailOrders.expireQuotes(state, state.lastTick);
		if (expired.isEmpty()) {
			return;
		}
		civ.markDirty();
		for (RailEdge edge : expired) {
			Notifications.tellRulers(server, state, edge.ownerVillageId,
				Component.literal("The quote for the line " + RailOrders.lineName(state, edge) + " expired"));
		}
	}

	public static void resume(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		List<Integer> waiting = civ.state().rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status == EdgeStatus.PLANNING)
			.map(e -> e.id)
			.toList();
		waiting.forEach(id -> submit(server, civ, id));
	}

	public static void submit(MinecraftServer server, CivServer civ, int edgeId) {
		CivWorldState state = civ.state();
		Optional<RailEdge> edge = state.rail.edge(edgeId).filter(e -> e.status == EdgeStatus.PLANNING);
		if (edge.isEmpty()) {
			return;
		}
		Optional<RailNode> from = state.rail.node(edge.get().fromNode);
		Optional<RailNode> to = state.rail.node(edge.get().toNode);
		if (from.isEmpty() || to.isEmpty()) {
			finish(server, civ, edgeId, new Outcome(null, "A node of the line is gone"));
			return;
		}
		Set<Long> closed = RailClosedCells.of(state, from.get().id(), to.get().id());
		NoiseTerrainProbe probe = new NoiseTerrainProbe(server.overworld());
		RailSettings settings = civ.railSettings();
		SearchLimits limits = new SearchLimits(settings.maxSearchNodes(), settings.maxRouteLength());
		int cantileverMinLength = settings.cantileverMinLength();
		try {
			civ.planningExecutor().execute(() -> {
				Outcome outcome = compute(probe, from.get(), to.get(), closed, limits, cantileverMinLength);
				server.execute(() -> finish(server, civ, edgeId, outcome));
			});
		} catch (RejectedExecutionException stopped) {
			LOGGER.debug("The rail planner is stopped");
		}
	}

	private static Outcome compute(TerrainProbe probe, RailNode from, RailNode to, Set<Long> closed,
		SearchLimits limits, int cantileverMinLength) {
		try {
			SearchResult result = RouteSearch.find(probe, from.position(), from.outward(), to.position(),
				to.outward(), closed, limits);
			if (result instanceof SearchResult.NotFound notFound) {
				return new Outcome(null, notFound.reason());
			}
			List<Waypoint> path =
				((SearchResult.Found) result).path();
			FitOutcome fitted = RailSplineFitter.attempt(from.position(), from.outward(), to.position(),
				to.outward(), path, probe, closed, cantileverMinLength);
			return switch (fitted) {
				case FitOutcome.Fitted f -> new Outcome(f.fit(), null);
				case FitOutcome.Unfit u -> new Outcome(null, u.reason());
			};
		} catch (RuntimeException broken) {
			LOGGER.warn("The rail planner failed", broken);
			return new Outcome(null, "planner error");
		}
	}

	private static void finish(MinecraftServer server, CivServer civ, int edgeId, Outcome outcome) {
		if (civ.planningStopped().get()) {
			return;
		}
		CivWorldState state = civ.state();
		Optional<RailEdge> edge = state.rail.edge(edgeId).filter(e -> e.status == EdgeStatus.PLANNING);
		if (edge.isEmpty()) {
			return;
		}
		int villageId = edge.get().ownerVillageId;
		if (outcome.fit == null) {
			RailOrders.failed(state, edgeId, outcome.failure);
		} else {
			RailOrders.planned(state, edgeId, outcome.fit, civ.railSettings(), state.lastTick);
		}
		civ.markDirty();
		state.villages.stream().filter(v -> v.id == villageId).findFirst()
			.ifPresent(v -> Notifications.tellRulers(server, state, villageId, Component.literal(v.chronicle.getLast())));
	}
}
