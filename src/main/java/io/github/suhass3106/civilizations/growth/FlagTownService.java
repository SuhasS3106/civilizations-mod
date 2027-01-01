package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.OutpostGround;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class FlagTownService {
	private static final String CANNOT_PAY = "the settlement cannot pay for its town hall";
	private static final String NO_SITE = "there is no site for a town hall near the centre";

	private record Street(Set<Pos> network, List<WorkItem> work) {
	}

	private FlagTownService() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(FlagTownService::tick);
	}

	private static void tick(MinecraftServer server) {
		CivWorldState state = CivServer.get(server).state();
		List<Village> waiting = state.villages.stream()
			.filter(v -> GrowthService.isTurnOf(v, server.getTickCount()) && needsTownHall(v))
			.toList();
		waiting.forEach(village -> runNow(server.overworld(), village));
	}

	private static boolean needsTownHall(Village village) {
		return village.kind == VillageKind.SETTLEMENT && village.autoGrowth && village.constructionQueue.isEmpty()
			&& village.backlog.isEmpty() && village.buildings.stream().noneMatch(b -> b.definitionId().equals(Building.TOWN_HALL));
	}

	public static boolean runNow(ServerLevel level, Village village) {
		CivServer civ = CivServer.get(level.getServer());
		if (!needsTownHall(village)) {
			return false;
		}
		Optional<BuildingDefinition> hall = civ.definitionFor(village, Building.TOWN_HALL)
			.filter(definition -> definition.level(1)
				.flatMap(first -> civ.templates().get(first.template(), 0)).isPresent());
		if (hall.isEmpty()) {
			return false;
		}
		if (!Cost.canPayAll(hall.get().levels().getFirst().cost(), village)) {
			return postpone(civ, village, CANNOT_PAY);
		}
		if (!WorldRoads.isScanAreaLoaded(level, village)) {
			if (!village.chronicle.contains(NO_SITE)) {
				WorldRoads.loadScanArea(level, village);
			}
			return false;
		}
		WorldTerrain terrain = new WorldTerrain(level);
		for (Street street : streets(level, civ, terrain, village)) {
			if (order(level, civ, terrain, village, hall.get(), street)) {
				return true;
			}
		}
		return postpone(civ, village, NO_SITE);
	}

	private static List<Street> streets(ServerLevel level, CivServer civ, WorldTerrain terrain, Village village) {
		List<Street> streets = new ArrayList<>();
		streets.add(new Street(civ.roads().network(level, village), List.of()));
		OutpostGround.around(terrain, village.centre).forEach(ground ->
			streets.add(new Street(ground.track(), ground.trackWork(terrain))));
		return streets;
	}

	private static boolean order(ServerLevel level, CivServer civ, WorldTerrain terrain, Village village,
			BuildingDefinition hall, Street street) {
		LevelDefinition first = hall.levels().getFirst();
		Optional<SiteSearch.Site> found = SiteSearch.find(village, first, hall.buffer(),
			GrowthService.rotations(civ, first), street.network(), civ.config().growthSiteTries(),
			civ.state().villages, civ.state().rail);
		if (found.isEmpty()) {
			return false;
		}
		SiteSearch.Site site = found.get();
		ConstructionOrders.Result result = ConstructionOrders.build(village, hall, 1, site.placed(), site.origin(),
			site.rotation(), street.network(), false,
			building -> BuildingModels.blocks(level, building), terrain, civ.config());
		if (result instanceof ConstructionOrders.Rejected) {
			return false;
		}
		village.backlog.addAll(street.work());
		civ.markDirty();
		return true;
	}

	private static boolean postpone(CivServer civ, Village village, String reason) {
		if (village.logOnce(reason)) {
			civ.markDirty();
		}
		return false;
	}
}
