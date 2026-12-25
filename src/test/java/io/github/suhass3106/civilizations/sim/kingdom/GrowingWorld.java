package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.StandingBlocks;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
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
			Knowledge.LIBRARY, "civilizations:refinery", "civilizations:gunpowder_factory")
		.map(id -> new BuildingDefinition(id, "test", List.of(levelOne(id)), 2)).toList();
	private static final Map<String, Integer> HIGHEST = Map.of(Building.ARMY_CAMP, 2, Knowledge.LIBRARY, 5,
		"civilizations:refinery", 2);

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
		simulation.advance(state, state.lastTick + Simulation.DAY_TICKS);
		List.copyOf(state.villages).stream()
			.filter(town -> plans.containsKey(town.siteKey) && !notLoaded.contains(town.id)).forEach(this::grow);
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
		Optional<BuildingDefinition> chosen = GrowthNeeds.definitionFor(town, town.need, DEFINITIONS);
		if (chosen.isEmpty()) {
			town.need = null;
		}
		chosen.filter(definition -> GrowthNeeds.affordable(town, definition.levels().getFirst(), CONFIG))
			.ifPresent(definition -> build(town, definition));
	}

	private void upgrade(Village town, Building building) {
		int highest = HIGHEST.getOrDefault(building.definitionId(), 1);
		if (building.level() >= highest) {
			town.need = null;
			return;
		}
		List<LevelDefinition> levels = IntStream.rangeClosed(1, highest)
			.mapToObj(number -> level(building.definitionId(), number)).toList();
		if (!GrowthNeeds.affordable(town, levels.get(building.level()), CONFIG)) {
			return;
		}
		Template from = SHAPES.get(levels.get(building.level() - 1).template(), building.rotation());
		Template to = SHAPES.get(levels.get(building.level()).template(), building.rotation());
		Pos origin = ConstructionOrders.upgradeOrigin(building, from, to);
		ConstructionOrders.Result result = ConstructionOrders.upgrade(town, building,
			new BuildingDefinition(building.definitionId(), "test", levels, 2), from.at(building.origin()), to.at(origin),
			origin, new Flat(), streets(plans.get(town.siteKey)), List.of(), state.rail);
		if (result instanceof ConstructionOrders.Ordered ordered) {
			town.growthJobId = ordered.jobIds().getLast();
		} else {
			refused.add(building.definitionId() + " " + building.level() + " " + result);
		}
		town.need = null;
	}

	private void build(Village town, BuildingDefinition definition) {
		Set<Pos> streets = streets(plans.get(town.siteKey));
		Optional<SiteSearch.Site> site = site(town, plans.get(town.siteKey), definition.id(), streets);
		if (site.isPresent() && ConstructionOrders.build(town, definition, 1, site.get().placed(), site.get().origin(),
				site.get().rotation(), streets, false, building -> StandingBlocks.NONE, new Flat(), CONFIG)
				instanceof ConstructionOrders.Ordered ordered) {
			town.growthJobId = ordered.jobIds().getLast();
		}
		town.need = null;
	}

	static Optional<SiteSearch.Site> site(Village town, SettlementPlan plan, String definitionId, Set<Pos> streets) {
		List<List<Template>> levels = IntStream.rangeClosed(1, HIGHEST.getOrDefault(definitionId, 1))
			.mapToObj(number -> IntStream.range(0, 4)
				.mapToObj(turn -> SHAPES.get(definitionId + "/level_" + number, turn)).toList()).toList();
		return SiteSearch.findWithRoom(town, levelOne(definitionId), 2, levels, streets, CONFIG.growthSiteTries(),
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
