package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.realm.Notifications;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Ids;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.SidingOrders;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingPlan;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingSurvey;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingSurvey.Land;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingSurvey.Start;
import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import io.github.suhass3106.civilizations.sim.world.IntPair;
import io.github.suhass3106.civilizations.world.Background;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class SidingOffers {
	private static final int INTERVAL_TICKS = 100;
	private static final String NO_PLACE = "the ground permits no siding";

	private SidingOffers() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> waiting(CivServer.get(server).state())
			.forEach(siding -> submit(server, CivServer.get(server), siding.id)));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.SIDINGS.isDue(server.getTickCount(), INTERVAL_TICKS)) {
				tick(server);
			}
		});
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		CivWorldState state = civ.state();
		if (!SidingOrders.closeLost(state).isEmpty()) {
			civ.markDirty();
		}
		if (waiting(state).isEmpty()) {
			state.villages.stream().flatMap(place -> wanted(civ, place).stream()).findFirst().ifPresent(edgeId -> {
				civ.markDirty();
				submit(server, civ, edgeId);
			});
		}
	}

	private static List<RailEdge> waiting(CivWorldState state) {
		return state.rail.edges.stream().filter(edge -> edge.isASiding() && edge.status == EdgeStatus.PLANNING).toList();
	}

	private static Optional<Integer> wanted(CivServer civ, Village place) {
		CivWorldState state = civ.state();
		if (!Stations.has(place, Stop.GOODS) || !Kingdoms.playerRules(state, place)) {
			return Optional.empty();
		}
		Set<Integer> served = new HashSet<>();
		state.rail.sidings.forEach(siding -> state.rail.edge(siding.edgeId())
			.filter(edge -> state.rail.villageOf(edge.toNode) == place.id).ifPresent(edge -> served.add(siding.campId())));
		return place.buildings.stream().filter(building -> !served.contains(building.id()) && isCamp(civ, building))
			.min(Comparator.comparingInt(Building::id))
			.flatMap(camp -> RailOrders.stationNodes(state, place.id).stream().findFirst()
				.flatMap(gate -> Claims.payer(state, place)
					.map(owner -> SidingOrders.want(state, place, owner.id, gate.id(), camp))));
	}

	private static boolean isCamp(CivServer civ, Building building) {
		return civ.definitions().get(building.definitionId()).filter(BuildingDefinition::isCamp).isPresent();
	}

	private static void submit(MinecraftServer server, CivServer civ, int edgeId) {
		CivWorldState state = civ.state();
		Optional<RailEdge> edge = state.rail.edge(edgeId);
		Optional<Village> place = edge.flatMap(siding -> SidingOrders.place(state, siding));
		Optional<Building> camp = place.flatMap(village -> state.rail.siding(edgeId)
			.flatMap(siding -> village.building(siding.campId())));
		Optional<LevelDefinition> platform = platform(civ);
		List<Template> models = platform.stream().flatMap(level -> Stream.of(CardinalDir.values())
			.flatMap(out -> civ.templates().get(level.template(), out.ordinal()).stream())).toList();
		if (camp.isEmpty() || models.size() < CardinalDir.values().length) {
			RailOrders.failed(state, edgeId, NO_PLACE);
			civ.markDirty();
			return;
		}
		RailSettings settings = civ.railSettings();
		TerrainProbe probe = new NoiseTerrainProbe(server.overworld());
		List<Start> starts = starts(state, place.get());
		Land land = land(state, edgeId, probe);
		Set<Pos> footprint = camp.get().footprint();
		long price = platform.get().cost().stream().mapToLong(Cost::amount).sum();
		Background.compute("The siding planner", civ.planningExecutor(), server,
			() -> SidingSurvey.cheapest(starts, footprint, models, land, settings,
				fit -> RailOrders.cost(fit.total(), settings)),
			plan -> finish(server, civ, edgeId, plan, price, probe), Optional.<SidingPlan>empty());
	}

	private static Optional<LevelDefinition> platform(CivServer civ) {
		return civ.definitions().get(Building.LOADING_PLATFORM).flatMap(definition -> definition.level(1));
	}

	private static List<Start> starts(CivWorldState state, Village place) {
		return RailOrders.stationNodes(state, place.id).stream()
			.flatMap(node -> Gate.freePlaces(state.rail, node.id()).stream().map(free -> new Start(node, free))).toList();
	}

	private static Land land(CivWorldState state, int edgeId, TerrainProbe probe) {
		Set<Long> taken = new HashSet<>();
		state.villages.stream().flatMap(village -> Stream.concat(village.buildings.stream(),
				village.constructionQueue.stream().map(job -> job.target)))
			.flatMap(building -> building.footprint().stream()).forEach(at -> taken.add(IntPair.key(at.x(), at.z())));
		state.villages.forEach(village -> taken.add(IntPair.key(village.centre.x(), village.centre.z())));
		state.rail.reservedByNode.values().stream().flatMap(Set::stream)
			.forEach(at -> taken.add(IntPair.key(at.x(), at.z())));
		return new Land(probe, (x, z) -> taken.contains(IntPair.key(x, z)) ? Optional.of(NO_PLACE) : Optional.empty(),
			LineCrossings.of(state.rail, edgeId));
	}

	private static void finish(MinecraftServer server, CivServer civ, int edgeId, Optional<SidingPlan> plan, long price,
			TerrainProbe probe) {
		CivWorldState state = civ.state();
		Optional<RailEdge> edge = state.rail.edge(edgeId).filter(siding -> siding.status == EdgeStatus.PLANNING);
		if (civ.planningStopped().get() || edge.isEmpty()) {
			return;
		}
		if (plan.isEmpty()) {
			RailOrders.failed(state, edgeId, NO_PLACE);
		} else if (SidingSurvey.isStillFree(plan.get(), land(state, edgeId, probe))
				&& Gate.freePlaces(state.rail, plan.get().gateNode()).contains(plan.get().gatePlace())) {
			SidingOrders.offer(state, edgeId, plan.get(), price, civ.railSettings(), state.lastTick);
			Notifications.tellRulers(server, state, edge.get().ownerVillageId,
				Component.translatable("civilizations.rail.siding_offered",
					SidingOrders.place(state, edge.get()).map(village -> village.name).orElse(""),
					Component.translatable("civilizations.building." + Ids.path(SidingOrders.campOf(state, edge.get())))));
		} else {
			submit(server, civ, edgeId);
		}
		civ.markDirty();
	}
}
