package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Siding;
import io.github.suhass3106.civilizations.sim.rail.SidingOrders;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;

public final class SidingPlatforms {
	private static final int INTERVAL_TICKS = 100;

	private SidingPlatforms() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TickSlot.SIDING_PLATFORMS.isDue(server.getTickCount(), INTERVAL_TICKS)) {
				tick(server.overworld());
			}
		});
	}

	public static void tick(ServerLevel level) {
		CivServer civ = CivServer.get(level.getServer());
		RailNetwork network = civ.state().rail;
		Optional<BuildingDefinition> definition = civ.definitions().get(Building.LOADING_PLATFORM);
		for (Siding siding : List.copyOf(network.sidings)) {
			Optional<Village> place = network.edge(siding.edgeId()).filter(edge -> edge.status == EdgeStatus.ACTIVE)
				.flatMap(edge -> SidingOrders.place(civ.state(), edge));
			if (siding.platformId() == Siding.NO_PLATFORM && place.isPresent() && definition.isPresent()) {
				network.replaceSiding(siding.withPlatform(order(level, civ, place.get(), definition.get(), siding)));
				civ.markDirty();
			}
		}
	}

	private static int order(ServerLevel level, CivServer civ, Village place, BuildingDefinition definition,
			Siding siding) {
		LevelDefinition first = definition.levels().getFirst();
		Optional<PlacedTemplate> site = civ.templates().get(first.template(), siding.rotation())
			.map(template -> template.at(siding.platform()));
		if (site.isPresent() && WorldRoads.isScanAreaLoaded(level, place)
				&& PlacementService.loaded(level, site.get().footprint(), definition.buffer())) {
			return ConstructionOrders.buildPaid(place, definition, site.get(), siding.platform(), siding.rotation(),
				civ.roads().network(level, place), new WorldTerrain(level));
		}
		ConstructionJob job = GrowthService.farJob(civ, place, ConstructionJob.Type.BUILD, place.newId(), definition.id(), 1,
			siding.platform(), siding.rotation(), first, List.of());
		place.constructionQueue.add(job);
		return job.target.id();
	}
}
