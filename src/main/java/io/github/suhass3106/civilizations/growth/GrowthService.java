package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.BuildingModels;
import io.github.suhass3106.civilizations.construction.DockGround;
import io.github.suhass3106.civilizations.construction.DockPaths;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.TownWalls;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.realm.BuildActions;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.kingdom.KingSupply;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.growth.FarGround;
import io.github.suhass3106.civilizations.sim.growth.FullTowns;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.StarFort;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GrowthService {
	public static final int INTERVAL_TICKS = 200;

	private static final String NOT_LOADED = "civilizations.message.site_not_loaded";
	private static final Logger LOGGER = LoggerFactory.getLogger(GrowthService.class);
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private GrowthService() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(GrowthService::tick);
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		List<Village> villages = civ.state().villages.stream()
			.filter(v -> isTurnOf(v, server.getTickCount()) && v.growthJobId == null
				&& (v.need != null || FortService.goesOn(v)) && !civ.dockSearches().isRunning(v))
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		for (Village village : villages) {
			run(level, village, false);
		}
		civ.dockSearches().tick(level, civ);
	}

	private static String runUnloadedNpc(ServerLevel level, CivServer civ, Village village, Need need,
			FarGround ground) {
		if (!village.constructionQueue.isEmpty()) {
			return "busy";
		}
		Optional<Building> standing = GrowthNeeds.toUpgrade(village, need);
		if (standing.isPresent()) {
			Building current = standing.get();
			Optional<LevelDefinition> next = civ.definitions().get(current.definitionId())
				.flatMap(def -> def.level(current.level() + 1));
			if (next.isEmpty()) {
				return noPlace(civ, village, current.definitionId(), "no higher level of " + current.definitionId());
			}
			Optional<SiteSearch.Site> place = upgradePlace(civ, village, current, next.get(), ground);
			if (place.isEmpty()) {
				return noPlace(civ, village, current.definitionId(), "no room for a higher level of " + current.definitionId());
			}
			KingSupply.payForTheWishOfTheKing(civ.state(), village, next.get().cost(), civ.config());
			if (!GrowthNeeds.affordable(village, next.get(), civ.config())) {
				return "cannot upgrade " + current.definitionId();
			}
			return queueUnloaded(civ, village, ConstructionJob.Type.UPGRADE, current.id(), current.definitionId(),
				current.level() + 1, place.get(), next.get())
				? "upgraded " + current.definitionId() : "cannot upgrade " + current.definitionId();
		}
		Optional<BuildingDefinition> chosen = GrowthNeeds.definitionFor(village, need, usableDefinitions(civ, village));
		if (chosen.isEmpty()) {
			return finish(village, "no building gives " + name(need));
		}
		BuildingDefinition definition = chosen.get();
		LevelDefinition levelOne = definition.levels().get(0);
		if (definition.waterside().isPresent()) {
			return noPlace(civ, village, definition.id(), "no known water for " + definition.id());
		}
		KingSupply.payForTheWishOfTheKing(civ.state(), village, levelOne.cost(), civ.config());
		if (!GrowthNeeds.affordable(village, levelOne, civ.config())) {
			return "cannot afford " + definition.id();
		}
		Optional<SiteSearch.Site> site = SiteSearch.findWithRoom(village, levelOne, definition.buffer(),
			List.of(rotations(civ, levelOne)), ground.network(), civ.config().growthSiteTries(), civ.state().villages,
			civ.state().rail, TownWalls.columns(level, village), ground);
		if (site.isEmpty()) {
			return noPlace(civ, village, definition.id(), "no site for " + definition.id());
		}
		return queueUnloaded(civ, village, ConstructionJob.Type.BUILD, village.newId(), definition.id(), 1, site.get(),
			levelOne) ? "ordered " + definition.id() : "cannot afford " + definition.id();
	}

	private static Optional<SiteSearch.Site> upgradePlace(CivServer civ, Village village, Building building,
			LevelDefinition next, FarGround ground) {
		Optional<BuildingDefinition> definition = civ.definitions().get(building.definitionId());
		Optional<Template> from = definition.flatMap(each -> each.level(building.level()))
			.flatMap(each -> civ.templates().get(each.template(), building.rotation()));
		Optional<Template> to = civ.templates().get(next.template(), building.rotation());
		if (from.isEmpty() || to.isEmpty()) {
			return Optional.empty();
		}
		Pos origin = ConstructionOrders.upgradeOrigin(building, from.get(), to.get());
		SiteSearch.Site site = new SiteSearch.Site(origin, building.rotation(), to.get().at(origin));
		return ground.fit(site, to.get()).filter(place -> PlacementValidator.validateUpgrade(village, building,
			definition.get(), place.placed().footprint(), place.placed().entrance(), ground.network(),
			civ.state().villages).isEmpty());
	}

	private static Optional<FarGround> farGround(ServerLevel level, Village village) {
		return village.siteKey == null ? Optional.empty()
			: WorldPlan.of(level).map(plan -> FarGround.of(plan.settlement(SiteKey.parse(village.siteKey))));
	}

	private static boolean queueUnloaded(CivServer civ, Village village, ConstructionJob.Type type, int buildingId,
			String definitionId, int level, SiteSearch.Site site, LevelDefinition def) {
		if (!Cost.payAll(def.cost(), village)) {
			return false;
		}
		ConstructionJob job = farJob(civ, village, type, buildingId, definitionId, level, site.origin(), site.rotation(),
			def, def.cost());
		village.constructionQueue.add(job);
		village.growthJobId = job.id;
		village.need = null;
		village.wantedBuilding = "";
		civ.markDirty();
		return true;
	}

	static ConstructionJob farJob(CivServer civ, Village village, ConstructionJob.Type type, int buildingId,
			String definitionId, int level, Pos origin, int rotation, LevelDefinition def, List<Cost> paid) {
		Optional<Template> tmpl = civ.templates().get(def.template(), rotation);
		Set<Pos> footprint = tmpl.map(t -> t.at(origin).footprint()).orElse(Set.of(origin));
		List<WorkItem> items = tmpl.map(t -> t.at(origin).blocks().entrySet().stream()
			.map(e -> new WorkItem(WorkKind.PLACE, e.getKey(), e.getValue(), null, 10))
			.toList())
			.filter(list -> !list.isEmpty())
			.orElse(List.of(new WorkItem(WorkKind.PLACE, origin, "minecraft:oak_planks", null, 40)));
		Building target = new Building(buildingId, definitionId, level, origin, rotation, footprint,
			def.effects().beds(), def.effects().jobSlots(), def.template());
		return new ConstructionJob(village.newId(), type, target, def.effects(), items, paid);
	}

	static boolean isTurnOf(Village village, int tick) {
		return Math.floorMod(tick + village.id, INTERVAL_TICKS) == 0;
	}

	public static String runNow(ServerLevel level, Village village) {
		return run(level, village, true);
	}

	static String run(ServerLevel level, Village village, boolean atOnce) {
		CivServer civ = CivServer.get(level.getServer());
		Need need = village.need;
		if (need == Need.WANTED_BUILDING && (Building.TRAIN_STATION.equals(village.wantedBuilding)
				|| Complexes.isComplex(village))) {
			return OutpostService.kingBuilding(level, civ, village) ? finish(village, "ordered " + village.wantedBuilding)
				: "waiting for a building site or funds";
		}
		if (FortService.goesOn(village) && WorldRoads.isScanAreaLoaded(level, village)) {
			return FortService.runNow(level, village);
		}
		if (need == null || !GrowthNeeds.allowed(village, civ.config())) {
			return "nothing needed";
		}
		if (!WorldRoads.isScanAreaLoaded(level, village)) {
			boolean npc = Kingdoms.of(civ.state(), village.id).filter(k -> !k.playerRuled()).isPresent();
			return farGround(level, village).filter(ground -> npc)
				.map(ground -> runUnloadedNpc(level, civ, village, need, ground)).orElse("area not loaded");
		}
		if (need == Need.WANTED_BUILDING && StarFort.isPart(village.wantedBuilding)) {
			return finish(village, FortService.runNow(level, village));
		}
		Optional<Building> standing = GrowthNeeds.toUpgrade(village, need);
		if (standing.isPresent()) {
			return upgrade(level, civ, village, standing.get());
		}
		Optional<BuildingDefinition> chosen = GrowthNeeds.definitionFor(village, need, usableDefinitions(civ, village));
		if (chosen.isEmpty()) {
			return finish(village, "no building gives " + name(need));
		}
		BuildingDefinition definition = chosen.get();
		LevelDefinition levelOne = definition.levels().get(0);
		KingSupply.payForTheWishOfTheKing(civ.state(), village, levelOne.cost(), civ.config());
		if (!GrowthNeeds.affordable(village, levelOne, civ.config())) {
			return "cannot afford " + definition.id();
		}
		List<List<Template>> levels = definition.levels().stream()
			.filter(each -> each == levelOne
				|| need.fromTheKing && civ.templates().get(each.template(), 0).isPresent())
			.map(each -> rotations(civ, each)).toList();
		Set<Pos> network = civ.roads().network(level, village);
		Optional<SiteSearch.Site> site = SiteSearch.findWithRoom(village, levelOne, definition.buffer(), levels, network,
			civ.config().growthSiteTries(), civ.state().villages, civ.state().rail, TownWalls.columns(level, village),
			DockGround.of(level, definition));
		if (site.isEmpty() && definition.waterside().isPresent()) {
			return farDock(level, civ, village, definition, network, atOnce);
		}
		if (site.isEmpty()) {
			return noPlace(civ, village, definition.id(), "no site for " + definition.id());
		}
		return order(level, civ, village, definition, site.get(), network, PathPlan.NONE);
	}

	private static String farDock(ServerLevel level, CivServer civ, Village village, BuildingDefinition definition,
			Set<Pos> network, boolean atOnce) {
		DockSearch search = new DockSearch(level, civ, village, definition, network);
		if (!atOnce) {
			civ.dockSearches().add(search);
			return "the village looks for water for " + definition.id();
		}
		while (!search.isFinished()) {
			search.search(DockSearches.WORK_IN_A_TICK);
		}
		return orderTheDock(level, civ, search);
	}

	static void finishDockSearch(ServerLevel level, CivServer civ, DockSearch search) {
		Village village = search.village();
		boolean wanted = village.growthJobId == null && village.need != null && WorldRoads.isScanAreaLoaded(level, village)
			&& GrowthNeeds.definitionFor(village, village.need, usableDefinitions(civ, village))
				.filter(search.definition()::equals).isPresent();
		if (wanted) {
			orderTheDock(level, civ, search);
		}
	}

	private static String orderTheDock(ServerLevel level, CivServer civ, DockSearch search) {
		Village village = search.village();
		BuildingDefinition definition = search.definition();
		if (search.place().isPresent()) {
			return order(level, civ, village, definition, search.place().get().site(),
				DockPaths.withPlannedPaths(village, search.network()), search.place().get().path());
		}
		if (search.surveying()) {
			return "the land for " + definition.id() + " is not surveyed yet";
		}
		String text = noPlace(civ, village, definition.id(), "no water for " + definition.id());
		if (search.missesChunks()) {
			FullTowns.unknownPlace(village, definition.id(), today(civ));
		}
		return text;
	}

	private static String order(ServerLevel level, CivServer civ, Village village, BuildingDefinition definition,
			SiteSearch.Site site, Set<Pos> network, PathPlan path) {
		ConstructionOrders.Result result = ConstructionOrders.build(village, village, definition, 1, site.placed(),
			site.origin(), site.rotation(), network, false, building -> BuildingModels.blocks(level, building),
			new WorldTerrain(level), civ.config(), new RailNetwork(), path);
		civ.markDirty();
		if (result instanceof ConstructionOrders.Ordered ordered) {
			village.growthJobId = ordered.jobIds().get(ordered.jobIds().size() - 1);
			village.need = null;
			String text = definition.id() + " planned by the village";
			village.log(text);
			return text;
		}
		PlacementValidator.Invalid problem = ((ConstructionOrders.Rejected) result).problems().get(0);
		return finish(village, definition.id() + " rejected: " + PlacementService.describe(problem));
	}

	private static String upgrade(ServerLevel level, CivServer civ, Village village, Building building) {
		Optional<LevelDefinition> next = civ.definitionFor(village, building.definitionId())
			.flatMap(definition -> definition.level(building.level() + 1))
			.filter(higher -> civ.templates().get(higher.template(), building.rotation()).isPresent());
		if (next.isEmpty()) {
			return noPlace(civ, village, building.definitionId(), "no higher level of " + building.definitionId());
		}
		KingSupply.payForTheWishOfTheKing(civ.state(), village, next.get().cost(), civ.config());
		if (!GrowthNeeds.affordable(village, next.get(), civ.config())) {
			return "cannot afford the upgrade of " + building.definitionId();
		}
		ActionResult result = BuildActions.upgrade(level, village, building.id());
		if (result.ok()) {
			village.growthJobId = village.constructionQueue.getLast().id;
		} else if (!result.messageKey().equals(NOT_LOADED)) {
			FullTowns.noPlace(village, building.definitionId(), today(civ));
		}
		return finish(village, building.definitionId() + (result.ok() ? " upgrade planned by the king"
			: " upgrade rejected: " + result.messageKey()));
	}

	private static String noPlace(CivServer civ, Village village, String building, String text) {
		FullTowns.noPlace(village, building, today(civ));
		civ.markDirty();
		return finish(village, text);
	}

	private static long today(CivServer civ) {
		return Time.day(civ.state().lastTick);
	}

	private static String finish(Village village, String text) {
		village.need = null;
		village.log(text);
		LOGGER.info("Village {}: {}", village.id, text);
		return text;
	}

	private static String name(Need need) {
		return need.name().toLowerCase(Locale.ROOT);
	}

	static List<BuildingDefinition> usableDefinitions(CivServer civ, Village village) {
		List<BuildingDefinition> usable = new ArrayList<>();
		for (BuildingDefinition definition : civ.definitionsFor(village)) {
			if (definition.levels().isEmpty()) {
				continue;
			}
			String template = definition.levels().get(0).template();
			if (civ.templates().get(template, 0).isPresent()) {
				usable.add(definition);
			} else if (WARNED.add(definition.id())) {
				LOGGER.warn("Growth skips {}: template {} is missing", definition.id(), template);
			}
		}
		return usable;
	}

	public static List<Template> rotations(CivServer civ, LevelDefinition level) {
		List<Template> rotations = new ArrayList<>();
		for (int rotation = 0; rotation < 4; rotation++) {
			rotations.add(civ.templates().get(level.template(), rotation).orElseThrow());
		}
		return rotations;
	}
}
