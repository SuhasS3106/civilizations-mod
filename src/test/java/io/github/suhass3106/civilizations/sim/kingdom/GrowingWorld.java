package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.StandingBlocks;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.growth.FullTowns;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class GrowingWorld {
	static final int Y = 70;
	static final SimConfig CONFIG = SimConfig.defaults();
	static final TestShapes SHAPES = new TestShapes();
	private static final int VILLAGE_DISTANCE = 400;
	private static final BattleRules RULES = new BattleRules(TestCatalogs.real(), Calibration.FIRST);
	private static final TopicTree TOPICS = new TopicTree(ResearchScene.TOPICS, RULES.catalog()::era);
	private static final List<BuildingDefinition> DEFINITIONS = Stream
		.of(Building.HOUSE, Building.LARGE_FIELD, Building.WAREHOUSE, Building.ARMY_CAMP, Building.STABLE,
			Building.SIEGE_WORKSHOP, Knowledge.LIBRARY, "civilizations:refinery", "civilizations:gunpowder_factory",
			"civilizations:gunsmith_shop", "civilizations:arsenal", "civilizations:cannon_post",
			"civilizations:steelworks", "civilizations:train_station", "civilizations:university",
			"civilizations:laboratory", "civilizations:vehicle_works", "civilizations:power_station",
			"civilizations:fuel_works", "civilizations:aircraft_works", "civilizations:radio_mast")
		.map(id -> new BuildingDefinition(id, "test", List.of(levelOne(id)), 2)).toList();
	private static final Map<String, Integer> HIGHEST = Map.of(Building.ARMY_CAMP, 2, Knowledge.LIBRARY, 5,
		"civilizations:refinery", 2, "civilizations:university", 3, "civilizations:laboratory", 3,
		"civilizations:power_station", 3);
	private static final int DEPOSIT_DISTANCE = 1500;

	private record Flat() implements TerrainView {
		@Override
		public String blockAt(Pos pos) {
			return pos.y() <= Y ? "minecraft:dirt" : "minecraft:air";
		}

		@Override
		public int surfaceY(int x, int z) {
			return Y;
		}

		@Override
		public boolean isLoose(String block) {
			return false;
		}

		@Override
		public boolean isAttachment(String block) {
			return false;
		}
	}

	final CivWorldState state = new CivWorldState();
	private final Simulation simulation =
		new Simulation(CONFIG, RailSettings.defaults(), KingdomSettings.defaults(), () -> RULES, () -> TOPICS);
	private final Map<String, SettlementPlan> plans = new HashMap<>();
	private final Set<Integer> notLoaded = new HashSet<>();
	final Set<String> refused = new HashSet<>();

	GrowingWorld() {
		simulation.setLandNews(() -> new LandReport(Relations.Borders.none(), state.kingdoms.stream()
			.collect(Collectors.toMap(kingdom -> kingdom.id, this::flagSpot))));
	}

	private Pos flagSpot(Kingdom kingdom) {
		return capital(kingdom).centre.offset(Flags.MIN_DISTANCE + 1, 0, 0);
	}

	Kingdom kingdom(int cell, int x, long seed) {
		List<SettlementPlan> settlements = IntStream.range(0, 3).mapToObj(index -> SettlementPlanner.plan(
			new SettlementSite(new SiteKey(cell, 0, index), index == 0, x, VILLAGE_DISTANCE * index, Y,
				"minecraft:plains", seed + index), SHAPES)).toList();
		settlements.forEach(plan -> plans.put(plan.site().key().text(), plan));
		return Founding.found(state, settlements, SHAPES, TestDefinitions::level, CONFIG);
	}

	Village capital(Kingdom kingdom) {
		return Villages.byId(state, kingdom.capitalId).orElseThrow();
	}

	void neverVisited(Kingdom kingdom) {
		notLoaded.addAll(kingdom.villageIds);
	}

	void day() {
		simulation.advance(state, state.lastTick + Time.DAY);
		List.copyOf(state.villages).stream()
			.filter(town -> plans.containsKey(town.siteKey) && !notLoaded.contains(town.id)).forEach(this::grow);
		state.kingdoms.forEach(this::claimDeposits);
		List.copyOf(state.villages).stream().filter(town -> town.kind == VillageKind.OUTPOST).forEach(this::growOutpost);
	}

	private void claimDeposits(Kingdom kingdom) {
		for (Kind kind : Kind.values()) {
			if (!KingBuildings.wantsADeposit(state, kingdom, TOPICS, kind)) {
				continue;
			}
			Village capital = capital(kingdom);
			Pos place = new Pos(capital.centre.x() + DEPOSIT_DISTANCE, Y, capital.centre.z() + kind.ordinal() * 200);
			Claims.ClaimResult result = Claims.start(state,
				new Territory.District("d:" + kingdom.id + ":" + kind.ordinal() + ":0", DepositLand.resource(kind)),
				Optional.empty(), capital, place, Time.day(state.lastTick));
			if (result instanceof Claims.Started started) {
				queueOutpostBuilding(Villages.byId(state, started.villageId()).orElseThrow(), OutpostNeeds.OUTPOST);
			} else {
				refused.add("claim " + kind + " " + result);
			}
		}
	}

	private void growOutpost(Village outpost) {
		outpost.backlog.clear();
		OutpostNeeds.next(state, outpost).ifPresent(id -> {
			Village payer = Claims.payer(state, outpost).orElseThrow();
			if (Cost.payAll(levelOne(id).cost(), payer)) {
				queueOutpostBuilding(outpost, id);
			}
		});
	}

	private static void queueOutpostBuilding(Village outpost, String id) {
		LevelDefinition level = levelOne(id);
		Pos origin = outpost.centre.offset(outpost.buildings.size() * 20, 0, 0);
		PlacedTemplate placed = SHAPES.get(level.template(), 0).at(origin);
		List<WorkItem> work = placed.blocks().entrySet().stream()
			.map(block -> new WorkItem(WorkKind.PLACE, block.getKey(), block.getValue(), null, 10)).toList();
		Building target = new Building(outpost.newId(), id, 1, origin, 0, placed.footprint(), level.effects().beds(),
			level.effects().jobSlots());
		outpost.constructionQueue.add(
			new ConstructionJob(outpost.newId(), ConstructionJob.Type.BUILD, target, level.effects(), work));
	}

	private void grow(Village town) {
		if (town.need == null || !GrowthNeeds.allowed(town, CONFIG)) {
			return;
		}
		Optional<Building> standing = GrowthNeeds.toUpgrade(town, town.need);
		if (standing.isPresent()) {
			upgrade(town, standing.get());
			return;
		}
		Set<String> finished = Research.finishedFor(state, town);
		Optional<BuildingDefinition> chosen = GrowthNeeds.definitionFor(town, town.need,
			DEFINITIONS.stream().map(definition -> definition.withTopics(finished)).toList());
		if (chosen.isEmpty()) {
			refused.add("no definition " + town.need + " " + town.wantedBuilding);
			if (!town.wantedBuilding.isEmpty()) {
				noPlace(town, town.wantedBuilding);
			}
			town.need = null;
		}
		chosen.ifPresent(definition -> KingSupply.payForTheWishOfTheKing(state, town,
			definition.levels().getFirst().cost(), CONFIG));
		chosen.filter(definition -> GrowthNeeds.affordable(town, definition.levels().getFirst(), CONFIG))
			.ifPresent(definition -> build(town, definition));
	}

	private void noPlace(Village town, String building) {
		FullTowns.noPlace(town, building, Time.day(state.lastTick));
	}

	private void upgrade(Village town, Building building) {
		int highest = HIGHEST.getOrDefault(building.definitionId(), 1);
		if (building.level() >= highest) {
			noPlace(town, building.definitionId());
			town.need = null;
			return;
		}
		List<LevelDefinition> levels = IntStream.rangeClosed(1, highest)
			.mapToObj(number -> level(building.definitionId(), number)).toList();
		KingSupply.payForTheWishOfTheKing(state, town, levels.get(building.level()).cost(), CONFIG);
		if (!GrowthNeeds.affordable(town, levels.get(building.level()), CONFIG)) {
			return;
		}
		Template from = SHAPES.get(levels.get(building.level() - 1).template(), building.rotation());
		Template to = SHAPES.get(levels.get(building.level()).template(), building.rotation());
		Pos origin = ConstructionOrders.upgradeOrigin(building, from, to);
		ConstructionOrders.Result result = ConstructionOrders.upgrade(town, town, building,
			new BuildingDefinition(building.definitionId(), "test", levels, 2), from.at(building.origin()), to.at(origin),
			origin, new Flat(), streets(plans.get(town.siteKey)), List.of(), state.rail);
		if (result instanceof ConstructionOrders.Ordered ordered) {
			town.growthJobId = ordered.jobIds().getLast();
		} else {
			refused.add(building.definitionId() + " " + building.level() + " " + result);
			noPlace(town, building.definitionId());
		}
		town.need = null;
	}

	private void build(Village town, BuildingDefinition definition) {
		Set<Pos> streets = streets(plans.get(town.siteKey));
		Optional<SiteSearch.Site> site = site(town, plans.get(town.siteKey), definition.id(),
			definition.levels().getFirst(), streets);
		if (site.isEmpty()) {
			refused.add("no site " + definition.id());
			noPlace(town, definition.id());
		}
		if (site.isPresent() && ConstructionOrders.build(town, definition, 1, site.get().placed(), site.get().origin(),
				site.get().rotation(), streets, false, building -> StandingBlocks.NONE, new Flat(), CONFIG)
				instanceof ConstructionOrders.Ordered ordered) {
			town.growthJobId = ordered.jobIds().getLast();
		}
		town.need = null;
	}

	static Optional<SiteSearch.Site> site(Village town, SettlementPlan plan, String definitionId, Set<Pos> streets) {
		return site(town, plan, definitionId, levelOne(definitionId), streets);
	}

	private static Optional<SiteSearch.Site> site(Village town, SettlementPlan plan, String definitionId,
			LevelDefinition first, Set<Pos> streets) {
		List<List<Template>> levels = IntStream.rangeClosed(1, HIGHEST.getOrDefault(definitionId, 1))
			.mapToObj(number -> IntStream.range(0, 4)
				.mapToObj(turn -> SHAPES.get(definitionId + "/level_" + number, turn)).toList()).toList();
		return SiteSearch.findWithRoom(town, first, 2, levels, streets, CONFIG.growthSiteTries(),
			List.of(), new CivWorldState().rail, plan.wallColumns(SHAPES));
	}

	static LevelDefinition levelOne(String definitionId) {
		return level(definitionId, 1);
	}

	private static LevelDefinition level(String definitionId, int number) {
		return TestDefinitions.level(
			new Plot(definitionId, number, definitionId + "/level_" + number, new Pos(0, 0, 0), 0));
	}

	static Set<Pos> streets(SettlementPlan plan) {
		Set<Pos> streets = new HashSet<>();
		for (Street street : Stream.concat(Stream.of(plan.square()), plan.streets().stream()).toList()) {
			for (int x = street.minX(); x <= street.maxX(); x++) {
				for (int z = street.minZ(); z <= street.maxZ(); z++) {
					streets.add(new Pos(x, Y, z));
				}
			}
		}
		return RoadNetwork.connected(plan.bell(), streets);
	}
}
