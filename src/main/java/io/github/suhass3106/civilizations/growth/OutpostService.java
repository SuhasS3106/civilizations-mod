package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.DockPaths;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.village.FlagPlanting;
import io.github.suhass3106.civilizations.sim.kingdom.KingSupply;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import java.util.HashSet;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class OutpostService {
	private static final String NO_SITE = "there is no site for a house near the station";

	private OutpostService() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(OutpostService::tick);
	}

	private static void tick(MinecraftServer server) {
		List<Village> outposts = CivServer.get(server).state().villages.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST && GrowthService.isTurnOf(v, server.getTickCount()))
			.toList();
		outposts.forEach(outpost -> runNow(server.overworld(), outpost));
		KingClaims.tick(server.overworld(), CivServer.get(server));
	}

	public static boolean runNow(ServerLevel level, Village outpost) {
		CivServer civ = CivServer.get(level.getServer());
		if (!WorldRoads.isScanAreaLoaded(level, outpost)) {
			return FarOutposts.grow(civ, outpost) || buildAHouse(level, civ, outpost);
		}
		Optional<BuildingDefinition> needed = OutpostNeeds.next(civ.state(), outpost)
			.flatMap(civ.definitions()::get)
			.filter(definition -> hasTemplate(civ, definition));
		if (needed.isEmpty()) {
			return buildAHouse(level, civ, outpost);
		}
		return Claims.payer(civ.state(), outpost).filter(payer -> canPay(payer, needed.get())
			&& order(level, civ, outpost, payer, needed.get())).isPresent();
	}

	private static boolean buildAHouse(ServerLevel level, CivServer civ, Village hamlet) {
		if (!OutpostNeeds.houseIsDue(civ.state(), hamlet)) {
			return false;
		}
		Optional<BuildingDefinition> house =
			GrowthNeeds.definitionFor(hamlet, Need.BEDS, GrowthService.usableDefinitions(civ, hamlet));
		Optional<Village> payer = Claims.payer(civ.state(), hamlet);
		if (house.isEmpty() || payer.isEmpty() || !canPay(payer.get(), house.get())) {
			return false;
		}
		if (!WorldRoads.isScanAreaLoaded(level, hamlet)) {
			if (!hamlet.chronicle.contains(NO_SITE)) {
				WorldRoads.loadScanArea(level, hamlet);
			}
			return false;
		}
		if (!order(level, civ, hamlet, payer.get(), house.get())) {
			if (hamlet.logOnce(NO_SITE)) {
				civ.markDirty();
			}
			return false;
		}
		hamlet.growthPoints -= StationTowns.HOUSE_POINTS;
		return true;
	}

	private static boolean hasTemplate(CivServer civ, BuildingDefinition definition) {
		return definition.level(1).flatMap(first -> civ.templates().get(first.template(), 0)).isPresent();
	}

	private static boolean canPay(Village payer, BuildingDefinition definition) {
		return Cost.canPayAll(definition.levels().getFirst().cost(), payer);
	}

	static boolean kingBuilding(ServerLevel level, CivServer civ, Village place) {
		if (!place.constructionQueue.isEmpty() || place.hasBuilding(place.wantedBuilding)) {
			return false;
		}
		if (Complexes.isComplex(place)) {
			if (WorldRoads.loadScanArea(level, place)) {
				return false;
			}
			if (place.paths.isEmpty()) {
				FlagPlanting.prepare(level, place);
				civ.markDirty();
			}
			if (!place.backlog.isEmpty()) {
				return false;
			}
		} else if (Stations.isBuiltOrOrdered(place)) {
			return false;
		}
		return civ.definitionFor(place, place.wantedBuilding)
			.filter(definition -> definition.canStandIn(place.kind) && hasTemplate(civ, definition))
			.flatMap(definition -> Claims.payer(civ.state(), place).map(payer -> {
				KingSupply.payForTheWishOfTheKing(civ.state(), place, definition.levels().getFirst().cost(), civ.config());
				return canPay(payer, definition) && order(level, civ, place, payer, definition);
			})).orElse(false);
	}

	private static boolean order(ServerLevel level, CivServer civ, Village outpost, Village payer,
			BuildingDefinition definition) {
		LevelDefinition first = definition.levels().getFirst();
		Village search = outpost;
		if (definition.isStation()) {
			search = outpost.copy();
			search.buildRadius = definition.reach(outpost, civ.config());
			if (WorldRoads.loadScanArea(level, search)) {
				return false;
			}
		}
		Set<Pos> network = civ.roads().network(level, search);
		WorldTerrain terrain = new WorldTerrain(level);
		Optional<SiteSearch.Site> found = SiteSearch.find(search, payer, first, definition.buffer(),
			GrowthService.rotations(civ, first), network, civ.config().growthSiteTries(), civ.state().villages,
			civ.state().rail, Set.of(), (site, template) -> {
				if (Complexes.isComplex(outpost) && PlacementValidator.isTooSteep(site.placed().footprint(), terrain,
						civ.config().complex().maxHeightDifference())) {
					return Optional.empty();
				}
				if (definition.isStation()) {
					Set<Pos> throat = new HashSet<>();
					PlacementService.stationThroatStrips(civ, definition, site.rotation(), site.origin()).forEach(throat::addAll);
					if (!PlacementValidator.validateThroat(outpost, civ.state().villages, civ.state().rail, throat).isEmpty()) {
						return Optional.empty();
					}
				}
				return Optional.of(site);
			});
		if (found.isEmpty()) {
			return false;
		}
		SiteSearch.Site site = found.get();
		PathPlan path = PathPlan.NONE;
		if (Complexes.isComplex(outpost)) {
			DockPaths.Answer answer = DockPaths.plan(level, civ, outpost, site.placed(), network);
			if (answer.problem().isPresent() || answer.surveying()) {
				return false;
			}
			path = answer.path();
		}
		ConstructionOrders.Result result = ConstructionOrders.build(outpost, payer, definition, 1, site.placed(),
			site.origin(), site.rotation(), network, false,
			building -> BuildingModels.blocks(level, building), terrain, civ.config(), civ.state().rail, path);
		civ.markDirty();
		return result instanceof ConstructionOrders.Ordered;
	}
}
