package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.rail.NoiseTerrainProbe;
import io.github.suhass3106.civilizations.rail.RailClosedCells;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.FitOutcome;
import io.github.suhass3106.civilizations.sim.rail.plan.LineBrief;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.rail.plan.LineSurvey;
import io.github.suhass3106.civilizations.sim.rail.plan.PlanTrace;
import io.github.suhass3106.civilizations.sim.rail.plan.RailSplineFitter;
import io.github.suhass3106.civilizations.sim.rail.plan.RouteSearch;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchLimits;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult;
import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import io.github.suhass3106.civilizations.sim.rail.plan.Waypoint;
import io.github.suhass3106.civilizations.world.Background;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class RailPlanDebug {
	private static final int PERIOD_TICKS = 10;
	private static final int SHOW_TICKS = 20 * 120;
	private static final double DRAW_RANGE = 160;
	private static final double TRACK_LIFT = 1.5;
	private static final double CELL_LIFT = 3;
	private static final float PARTICLE_SCALE = 1.5F;
	private static final DustParticleOptions FINE = new DustParticleOptions(0x43A047, PARTICLE_SCALE);
	private static final DustParticleOptions TIGHT = new DustParticleOptions(0xE53935, PARTICLE_SCALE);
	private static final DustParticleOptions STEEP = new DustParticleOptions(0xFB8C00, PARTICLE_SCALE);
	private static final Map<UUID, Shown> SHOWN = new ConcurrentHashMap<>();

	private record Shown(List<Waypoint> cells, PlanTrace trace, int until) {
	}

	private record Result(String summary, List<Waypoint> cells, Optional<PlanTrace> trace) {
	}

	private RailPlanDebug() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(RailPlanDebug::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			SHOWN.remove(handler.getPlayer().getUUID()));
	}

	public static Component start(ServerPlayer player, int fromId, int toId) {
		MinecraftServer server = player.level().getServer();
		CivServer civ = CivServer.get(server);
		Optional<RailNode> from = civ.state().rail.node(fromId);
		Optional<RailNode> to = civ.state().rail.node(toId);
		if (from.isEmpty() || to.isEmpty()) {
			return Component.translatable("civilizations.rail.no_node", from.isEmpty() ? fromId : toId);
		}
		Set<Long> closed = RailClosedCells.of(civ.state(), fromId, toId);
		TerrainProbe probe = new NoiseTerrainProbe(server.overworld());
		RailSettings settings = civ.railSettings();
		UUID viewer = player.getUUID();
		Optional<Gate.Places> places = Gate.choose(civ.state().rail, fromId, toId);
		JunctionSpec start = Gate.place(from.get(), places.map(Gate.Places::from).orElse(Gate.MIDDLE));
		JunctionSpec end = Gate.place(to.get(), places.map(Gate.Places::to).orElse(Gate.MIDDLE));
		LineBrief brief = new LineBrief(start, end, probe, closed, settings.cantileverMinLength(), 1, 1,
			LineCrossings.of(civ.state().rail, RailEdge.NONE));
		try {
			civ.planningExecutor().execute(() -> {
				Result result = compute(brief, settings);
				Background.answer("The rail plan", server, () -> show(server, viewer, fromId, toId, result));
			});
		} catch (RejectedExecutionException stopped) {
			return Component.translatable("civilizations.rail.planner_stopped");
		}
		return Component.translatable("civilizations.rail.debug_planning", fromId, toId);
	}

	private static Result compute(LineBrief brief, RailSettings settings) {
		SearchLimits limits = new SearchLimits(settings.maxSearchNodes(), settings.maxRouteLength());
		SearchResult search = RouteSearch.find(brief, limits);
		if (search instanceof SearchResult.NotFound notFound) {
			return new Result("route search failed: " + notFound.reason(), List.of(), Optional.empty());
		}
		List<Waypoint> cells = ((SearchResult.Found) search).path();
		LineSurvey.Survey survey = LineSurvey.explain(brief, limits, fit -> RailOrders.cost(fit.total(), settings));
		FitOutcome outcome = survey.outcome();
		String verdict = switch (outcome) {
			case FitOutcome.Fitted fitted -> "the curve fits (" + survey.how() + "), "
				+ Math.round(fitted.fit().length()) + " blocks, " + RailOrders.cost(fitted.fit().total(), settings)
				+ " crowns";
			case FitOutcome.Unfit unfit -> "failed: " + unfit.reason() + " (" + survey.how() + ")";
		};
		List<CubicBezier3D> curve = switch (outcome) {
			case FitOutcome.Fitted fitted -> fitted.fit().segments();
			case FitOutcome.Unfit unfit -> unfit.tried();
		};
		Optional<PlanTrace> trace = curve.isEmpty() ? Optional.empty() : Optional.of(PlanTrace.of(curve));
		double rise = Math.abs(brief.to().position().y() - brief.from().position().y());
		String summary = verdict + "\nroute search: " + cells.size() + " cells, " + Math.round(RouteSearch.length(cells))
			+ " blocks\nclimb " + Math.round(rise) + " blocks, needs " + Math.round(RailSplineFitter.trackToClimb(rise))
			+ " blocks of track" + trace.map(RailPlanDebug::describe).orElse("\nno curve was tried");
		return new Result(summary, cells, trace);
	}

	private static String describe(PlanTrace trace) {
		String text = "\ncurve tried: " + Math.round(trace.length()) + " blocks, " + trace.tightCount()
			+ " blocks too tight, " + trace.steepCount() + " blocks too steep";
		return trace.sharpest().filter(PlanTrace.Point::tight)
			.map(p -> text + "\nsharpest spot at " + format(p.at()) + ": radius " + Math.round(p.radius())
				+ ", radius on the map " + Math.round(Math.min(p.mapRadius(), 9999)) + " (needs "
				+ Math.round(LineBrief.MIN_RADIUS) + ")"
				+ (p.tightOnTheMap() ? ", a sharp bend" : ", a sharp hilltop or dip, not a bend"))
			.orElse(text);
	}

	private static String format(Vec3d at) {
		return String.format(Locale.ROOT, "%d %d %d", Math.round(at.x()), Math.round(at.y()), Math.round(at.z()));
	}

	private static void show(MinecraftServer server, UUID viewer, int fromId, int toId, Result result) {
		ServerPlayer player = server.getPlayerList().getPlayer(viewer);
		if (player == null) {
			return;
		}
		player.sendSystemMessage(
			Component.translatable("civilizations.rail.debug_result", fromId, toId, result.summary()));
		result.trace().ifPresentOrElse(
			trace -> SHOWN.put(viewer, new Shown(result.cells(), trace, server.getTickCount() + SHOW_TICKS)),
			() -> SHOWN.remove(viewer));
	}

	private static void tick(MinecraftServer server) {
		if (SHOWN.isEmpty() || server.getTickCount() % PERIOD_TICKS != 0) {
			return;
		}
		for (Map.Entry<UUID, Shown> entry : SHOWN.entrySet()) {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null || server.getTickCount() > entry.getValue().until()) {
				SHOWN.remove(entry.getKey());
			} else if (player.level().dimension() == Level.OVERWORLD) {
				draw(player, entry.getValue());
			}
		}
	}

	private static void draw(ServerPlayer player, Shown shown) {
		ServerLevel level = player.level();
		for (PlanTrace.Point point : shown.trace().points()) {
			Vec3d at = point.at();
			if (Math.hypot(at.x() - player.getX(), at.z() - player.getZ()) <= DRAW_RANGE) {
				DustParticleOptions dust = point.tight() ? TIGHT : point.steep() ? STEEP : FINE;
				level.sendParticles(player, dust, true, true, at.x(), at.y() + TRACK_LIFT, at.z(), 1, 0, 0, 0, 0);
			}
		}
		for (Waypoint cell : shown.cells()) {
			if (Math.hypot(cell.x() - player.getX(), cell.z() - player.getZ()) <= DRAW_RANGE) {
				level.sendParticles(player, ParticleTypes.END_ROD, true, true, cell.x() + 0.5,
					cell.groundY() + CELL_LIFT, cell.z() + 0.5, 1, 0, 0, 0, 0);
			}
		}
	}
}
