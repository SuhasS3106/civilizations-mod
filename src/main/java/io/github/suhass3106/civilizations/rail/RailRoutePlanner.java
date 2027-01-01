package io.github.suhass3106.civilizations.rail;

import com.mojang.logging.LogUtils;
import io.github.suhass3106.civilizations.realm.Notifications;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Ids;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.plan.BranchSite;
import io.github.suhass3106.civilizations.sim.rail.plan.FitOutcome;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import io.github.suhass3106.civilizations.sim.rail.plan.Joined;
import io.github.suhass3106.civilizations.sim.rail.plan.LineBrief;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.rail.plan.LineSurvey;
import io.github.suhass3106.civilizations.sim.rail.plan.PassingPlaces;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchLimits;
import io.github.suhass3106.civilizations.sim.rail.plan.TracksBeside;
import io.github.suhass3106.civilizations.sim.world.IntPair;
import io.github.suhass3106.civilizations.world.Background;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.function.LongPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

public final class RailRoutePlanner {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int EXPIRY_CHECK_TICKS = 100;
	private static final double CROSSING_STEP = 8;

	private RailRoutePlanner() {
	}

	private static final int LAND_FOR_LATER = 2;

	private record Outcome(FitResult fit, String failure, Optional<String> obstacle, Predicate<RailNetwork> isStillSafe) {
		static Outcome failed(String why) {
			return new Outcome(null, why, Optional.empty(), network -> true);
		}
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(RailRoutePlanner::resume);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.RAIL_QUOTES.isDue(server.getTickCount(), EXPIRY_CHECK_TICKS)) {
				expireQuotes(server);
			}
		});
	}

	public static void expireQuotes(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		CivWorldState state = civ.state();
		List<RailEdge> expired = RailOrders.expireQuotes(state, state.lastTick);
		for (int id : state.rail.surveys) {
			state.rail.edge(id).ifPresent(edge -> {
				if (RailOrders.canGrow(state.rail, edge)) {
					surveyTracks(server, civ, edge);
				} else {
					submit(server, civ, id);
				}
			});
		}
		state.rail.surveys.clear();
		if (expired.isEmpty()) {
			return;
		}
		civ.markDirty();
		for (RailEdge edge : expired) {
			Notifications.tellRulers(server, state, edge.ownerVillageId,
				Component.translatable("civilizations.rail.quote_expired", RailOrders.lineName(state, edge)));
		}
	}

	public static void resume(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		List<Integer> waiting = civ.state().rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status == EdgeStatus.PLANNING && !e.isASiding())
			.map(e -> e.id)
			.toList();
		civ.state().rail.surveys.removeAll(waiting);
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
			finish(server, civ, edgeId, Outcome.failed("A node of the line is gone"));
			return;
		}
		Set<Long> closed = RailClosedCells.of(state, from.get().id(), to.get().id());
		NoiseTerrainProbe probe = new NoiseTerrainProbe(server.overworld());
		RailSettings settings = civ.railSettings();
		int tracks = Math.max(RailOrders.mostTracks(state, edge.get()),
			Math.min(LAND_FOR_LATER, Gate.tracksWithRoom(state.rail, edge.get())));
		LineBrief brief = new LineBrief(Gate.place(from.get(), edge.get().fromPlace),
			Gate.place(to.get(), edge.get().toPlace), probe, closed, settings.cantileverMinLength(), tracks,
			edge.get().side, LineCrossings.of(state.rail, edgeId));
		TracksBeside.Buildings buildings = buildings(state);
		boolean isShared = state.rail.dealOn(edgeId).isPresent();
		List<BranchSite> sites = isShared ? List.of()
			: BranchSite.of(state.rail, edge.get(), kingdomOf(state, edge.get().ownerVillageId));
		List<LineBrief> overTheLand = overTheLand(civ, server, brief, edge.get());
		inTheBackground(server, civ, () -> firstThatFits(overTheLand, sites, edgeId, settings, buildings), outcome -> {
			if (outcome.isStillSafe.test(state.rail)) {
				finish(server, civ, edgeId, outcome);
			} else {
				submit(server, civ, edgeId);
			}
		});
	}

	private static List<LineBrief> overTheLand(CivServer civ, MinecraftServer server, LineBrief brief,
			RailEdge edge) {
		CivWorldState state = civ.state();
		Optional<Territory> land = civ.territory().territory(civ, server.overworld());
		if (land.isEmpty()) {
			return List.of(brief);
		}
		Optional<RailDeal> deal = state.rail.dealOn(edge.id);
		Optional<Kingdom> owner = Kingdoms.of(state, edge.ownerVillageId);
		Set<Integer> partners = deal
			.map(agreement -> agreement.parties.stream().map(RailDeal.Party::kingdomId).collect(Collectors.toSet()))
			.orElseGet(() -> owner.stream().map(kingdom -> kingdom.id).collect(Collectors.toSet()));
		List<LineBrief> briefs = new ArrayList<>(List.of(brief.over(foreignTo(land.get(), partners))));
		if (deal.isPresent() && owner.isPresent()) {
			Set<Integer> atPeace = state.kingdoms.stream().map(kingdom -> kingdom.id)
				.filter(id -> !Wars.atWar(state, owner.get().id, id)).collect(Collectors.toSet());
			briefs.add(brief.over(foreignTo(land.get(), atPeace)));
		}
		return briefs;
	}

	private static LongPredicate foreignTo(Territory land, Set<Integer> open) {
		Map<Long, Boolean> known = new ConcurrentHashMap<>();
		return chunk -> known.computeIfAbsent(chunk, key -> {
			ChunkKey at = ChunkKey.unpack(key);
			return kingdomAt(land, at).filter(kingdom -> !open.contains(kingdom)).isPresent();
		});
	}

	private static Optional<Integer> kingdomAt(Territory land, ChunkKey chunk) {
		return land.holderAt(chunk.x(), chunk.z()).map(Territory.Holder::kingdomId);
	}

	private static Set<Integer> crossed(Territory land, RailSpline line) {
		return DoubleStream.iterate(0, s -> s < line.length(), s -> s + CROSSING_STEP)
			.mapToObj(s -> Pos.containing(line.sampleAt(s)))
			.flatMap(at -> kingdomAt(land, ChunkKey.ofBlock(at.x(), at.z())).stream())
			.collect(Collectors.toSet());
	}

	private static Outcome firstThatFits(List<LineBrief> briefs, List<BranchSite> sites, int edgeId,
			RailSettings settings, TracksBeside.Buildings buildings) {
		Outcome outcome = compute(briefs.getFirst(), sites, edgeId, settings, buildings);
		for (int next = 1; next < briefs.size() && outcome.fit == null; next++) {
			outcome = compute(briefs.get(next), sites, edgeId, settings, buildings);
		}
		return outcome;
	}

	private static Set<Integer> kingdomOf(CivWorldState state, int villageId) {
		return Kingdoms.of(state, villageId).map(kingdom -> Set.copyOf(kingdom.villageIds)).orElse(Set.of(villageId));
	}

	private static <T> void inTheBackground(MinecraftServer server, CivServer civ, Supplier<T> work, Consumer<T> done) {
		try {
			civ.planningExecutor().execute(() -> {
				T result = work.get();
				Background.answer("The rail planner", server, () -> done.accept(result));
			});
		} catch (RejectedExecutionException stopped) {
			LOGGER.debug("The rail planner is stopped");
		}
	}

	private static TracksBeside.Buildings buildings(CivWorldState state) {
		Map<Long, String> names = new HashMap<>();
		for (Village village : state.villages) {
			for (Building building : village.buildings) {
				building.footprint().forEach(at -> names.put(IntPair.key(at.x(), at.z()), building.definitionId()));
			}
		}
		return (x, z) -> Optional.ofNullable(names.get(IntPair.key(x, z)));
	}

	public static void surveyTracks(MinecraftServer server, CivServer civ, RailEdge edge) {
		int most = RailOrders.mostTracks(civ.state(), edge);
		RailSpline first = edge.spline();
		List<BridgeSpan> bridges = edge.bridges;
		int side = edge.side;
		NoiseTerrainProbe probe = new NoiseTerrainProbe(server.overworld());
		TracksBeside.Buildings buildings = buildings(civ.state());
		LineCrossings lines = LineCrossings.of(civ.state().rail, edge.id);
		TracksBeside.OldTracks old = new TracksBeside.OldTracks(edge.tracks, edge.joints());
		inTheBackground(server, civ, () -> TracksBeside.of(first, side, bridges, most, probe, buildings, lines)
				.upgrade(first, side, bridges, probe, old),
			beside -> offerTracks(server, civ, edge.id, beside));
	}

	private static void offerTracks(MinecraftServer server, CivServer civ, int edgeId, TracksBeside beside) {
		CivWorldState state = civ.state();
		Optional<RailEdge> edge = state.rail.edge(edgeId);
		if (civ.planningStopped().get() || edge.isEmpty()) {
			return;
		}
		boolean isOffered = RailOrders.offerTracks(state, edgeId, beside, civ.railSettings(), state.lastTick);
		civ.markDirty();
		tellAboutObstacle(server, state, edge.get(), beside.obstacle());
		if (isOffered) {
			Notifications.tellRulers(server, state, edge.get().ownerVillageId,
				Component.translatable("civilizations.rail.tracks_offered", RailOrders.lineName(state, edge.get())));
		}
	}

	private static void tellAboutObstacle(MinecraftServer server, CivWorldState state, RailEdge edge,
			Optional<String> obstacle) {
		String line = RailOrders.lineName(state, edge);
		obstacle.ifPresent(what -> Notifications.tellRulers(server, state, edge.ownerVillageId, switch (what) {
			case TracksBeside.TIGHT_CURVE -> Component.translatable("civilizations.rail.curve_in_the_way", line);
			case TracksBeside.OTHER_LINE -> Component.translatable("civilizations.rail.line_in_the_way", line);
			default -> Component.translatable("civilizations.rail.building_in_the_way", line,
				Component.translatable("civilizations.building." + Ids.path(what)));
		}));
	}

	private static Outcome compute(LineBrief brief, List<BranchSite> sites, int edgeId, RailSettings settings,
			TracksBeside.Buildings buildings) {
		try {
			SearchLimits limits = new SearchLimits(settings.maxSearchNodes(), settings.maxRouteLength());
			ToDoubleFunction<FitResult> cost = fit -> RailOrders.cost(fit.work().getFirst(), settings);
			Outcome direct = switch (LineSurvey.widest(brief, limits, fit -> RailOrders.cost(fit.total(), settings))) {
				case FitOutcome.Fitted f -> withRoomBeside(f.fit(), brief, edgeId, buildings);
				case FitOutcome.Unfit u -> Outcome.failed(u.reason());
			};
			return sites.stream().flatMap(site -> site.cheapest(brief, limits, cost)
					.map(fit -> new Outcome(fit, null, Optional.empty(), network -> site.isStillSafe(network, edgeId, fit)))
					.stream())
				.filter(branch -> direct.fit == null || cost.applyAsDouble(branch.fit) < cost.applyAsDouble(direct.fit))
				.min(Comparator.comparingDouble(branch -> cost.applyAsDouble(branch.fit))).orElse(direct);
		} catch (RuntimeException broken) {
			LOGGER.warn("The rail planner failed", broken);
			return Outcome.failed("planner error");
		}
	}

	private static Outcome withRoomBeside(FitResult fit, LineBrief brief, int edgeId,
			TracksBeside.Buildings buildings) {
		TracksBeside beside = TracksBeside.of(new RailSpline(fit.segments()), brief.side(), fit.bridges(),
			brief.tracks(), brief.probe(), buildings, brief.lines());
		Joined toPass = PassingPlaces.of(new RailSpline(fit.segments()), brief.side(), fit.bridges(), brief.probe(),
			buildings, brief.lines());
		return new Outcome(fit.withWork(beside.work()).withPlacesToPass(toPass), null, beside.obstacle(),
			network -> brief.isStillSafe(fit, LineCrossings.of(network, edgeId)));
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
			offerToThePartners(server, civ, edgeId);
		}
		civ.markDirty();
		Villages.byId(state, villageId)
			.ifPresent(v -> Notifications.tellRulers(server, state, villageId, Component.literal(v.chronicle.getLast())));
		tellAboutObstacle(server, state, edge.get(), outcome.obstacle);
	}

	private static void offerToThePartners(MinecraftServer server, CivServer civ, int edgeId) {
		CivWorldState state = civ.state();
		Optional<RailEdge> edge = state.rail.edge(edgeId).filter(e -> state.rail.dealOn(edgeId).isPresent());
		civ.territory().territory(civ, server.overworld()).ifPresent(land -> edge.ifPresent(line -> {
			RailMaintenance.checkLand(state, chunk -> kingdomAt(land, chunk).orElse(RailEdge.NONE));
			RailDeals.routed(state, edgeId, crossed(land, line.spline()));
		}));
	}
}
