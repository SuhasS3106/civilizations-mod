package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders.Ordered;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders.Rejected;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.world.FortWork;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.StarFort;
import io.github.suhass3106.civilizations.sim.world.StarFort.Part;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;

final class FortService {
	static final String NO_WALL = "no wall for a star fort";
	static final String READY = "the star fort is ready";
	private static final Map<WorldPlan, Map<String, List<Part>>> PLANS = new WeakHashMap<>();

	private FortService() {
	}

	static boolean goesOn(Village village) {
		return village.need == null && FortWork.hasStarted(village);
	}

	static String runNow(ServerLevel level, Village village) {
		CivServer civ = CivServer.get(level.getServer());
		if (!GrowthNeeds.allowed(village, civ.config())) {
			return "not allowed";
		}
		List<Part> plan = plan(level, village);
		if (plan.isEmpty()) {
			return NO_WALL;
		}
		Function<Part, PlacedTemplate> placed = part ->
			civ.templates().get(part.kind().templateId, part.rotation()).orElseThrow().at(part.origin());
		Optional<Part> next = FortWork.next(village, plan, placed);
		if (next.isEmpty()) {
			long blocked = FortWork.blocked(village, plan, placed);
			return blocked == 0 ? READY : READY + ", buildings stop " + blocked + " parts";
		}
		return civ.definitionFor(village, next.get().kind().definitionId)
			.map(definition -> order(level, civ, village, definition, next.get(), placed.apply(next.get())))
			.orElse("no definition");
	}

	private static String order(ServerLevel level, CivServer civ, Village village, BuildingDefinition definition, Part part,
			PlacedTemplate placed) {
		if (!GrowthNeeds.affordable(village, definition.levels().getFirst(), civ.config())) {
			return "cannot afford " + definition.id();
		}
		return switch (ConstructionOrders.buildFortPart(village, definition, placed, part.origin(), part.rotation(),
				civ.roads().network(level, village), new WorldTerrain(level))) {
			case Ordered ordered -> {
				village.growthJobId = ordered.jobIds().getLast();
				civ.markDirty();
				yield definition.id() + " planned by the village";
			}
			case Rejected rejected -> definition.id() + " rejected: "
				+ PlacementService.describe(rejected.problems().getFirst());
		};
	}

	private static List<Part> plan(ServerLevel level, Village village) {
		return village.siteKey == null ? List.of() : WorldPlan.of(level)
			.map(world -> PLANS.computeIfAbsent(world, any -> new HashMap<>()).computeIfAbsent(village.siteKey,
				site -> StarFort.plan(world.settlement(SiteKey.parse(site)), world.shapes()))).orElse(List.of());
	}
}
