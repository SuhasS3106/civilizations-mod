package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

public final class ConstructionOrders {
	public sealed interface Result permits Ordered, Rejected {
	}

	public record Ordered(List<Integer> jobIds) implements Result {
	}

	public record Rejected(List<Invalid> problems) implements Result {
	}

	private ConstructionOrders() {
	}

	public static Result build(Village village, BuildingDefinition definition, int level, PlacedTemplate site, Pos origin,
			int rotation, Set<Pos> network, boolean demolishConfirmed, Function<Building, StandingBlocks> blocksOf,
			TerrainView terrain, SimConfig config) {
		return build(village, village, definition, level, site, origin, rotation, network, demolishConfirmed, blocksOf,
			terrain, config);
	}

	public static Result build(Village village, Village funds, BuildingDefinition definition, int level, PlacedTemplate site,
			Pos origin, int rotation, Set<Pos> network, boolean demolishConfirmed, Function<Building, StandingBlocks> blocksOf,
			TerrainView terrain, SimConfig config) {
		return build(village, funds, definition, level, site, origin, rotation, network, demolishConfirmed, blocksOf,
			terrain, config, new RailNetwork());
	}

	public static Result build(Village village, BuildingDefinition definition, int level, PlacedTemplate site, Pos origin,
			int rotation, Set<Pos> network, boolean demolishConfirmed, Function<Building, StandingBlocks> blocksOf,
			TerrainView terrain, SimConfig config, RailNetwork rail) {
		return build(village, village, definition, level, site, origin, rotation, network, demolishConfirmed, blocksOf,
			terrain, config, rail);
	}

	public static Result build(Village village, Village funds, BuildingDefinition definition, int level, PlacedTemplate site,
			Pos origin, int rotation, Set<Pos> network, boolean demolishConfirmed, Function<Building, StandingBlocks> blocksOf,
			TerrainView terrain, SimConfig config, RailNetwork rail) {
		return build(village, funds, definition, level, site, origin, rotation, network, demolishConfirmed, blocksOf,
			terrain, config, rail, PathPlan.NONE);
	}

	public static Result build(Village village, Village funds, BuildingDefinition definition, int level, PlacedTemplate site,
			Pos origin, int rotation, Set<Pos> roads, boolean demolishConfirmed, Function<Building, StandingBlocks> blocksOf,
			TerrainView terrain, SimConfig config, RailNetwork rail, PathPlan path) {
		Set<Pos> network = path.joinedTo(roads);
		LevelDefinition levelDefinition = definition.levels().get(level - 1);
		List<Invalid> problems = new ArrayList<>(PlacementValidator.validate(village, funds, levelDefinition,
			site.footprint(), site.entrance(), network, definition.buffer(), demolishConfirmed,
			definition.reach(village, config)));
		Set<Pos> columns = Pos.columns(site.footprint());
		List<Building> overlapped = demolishConfirmed
			? village.buildings.stream()
				.filter(b -> b.footprint().stream().anyMatch(p -> columns.contains(new Pos(p.x(), 0, p.z()))))
				.sorted(Comparator.comparingInt(Building::id))
				.toList()
			: List.of();
		if (overlapped.stream().anyMatch(b -> RailRules.stationBusy(rail, village.id, b.id()))) {
			problems.add(Invalid.STATION_BUSY);
		}
		if (!problems.contains(Invalid.CANNOT_AFFORD) && !canAffordAfterDemolition(funds, levelDefinition, overlapped, config)) {
			problems.add(Invalid.CANNOT_AFFORD);
		}
		if (!problems.isEmpty()) {
			return new Rejected(problems);
		}

		List<Integer> jobIds = new ArrayList<>();
		for (Building b : overlapped) {
			jobIds.add(queueDemolition(village, funds, b, blocksOf.apply(b), config));
		}
		payLevel(funds, levelDefinition);
		jobIds.add(queueNew(village, definition, level, site, origin, rotation, network,
			otherFootprints(village, overlapped), terrain, path));
		if (definition.isStation()) {
			village.buildRadius = definition.reach(village, config);
		}
		return new Ordered(jobIds);
	}

	public static Result buildFortPart(Village village, BuildingDefinition definition, PlacedTemplate site, Pos origin,
			int rotation, Set<Pos> network, TerrainView terrain) {
		LevelDefinition level = definition.levels().getFirst();
		List<Invalid> problems = PlacementValidator.validate(village, level, site.footprint(), site.entrance(), network,
				definition.buffer(), false).stream()
			.filter(problem -> problem != Invalid.NOT_ON_ROAD && problem != Invalid.OUTSIDE_RADIUS).toList();
		if (!problems.isEmpty()) {
			return new Rejected(problems);
		}
		payLevel(village, level);
		return new Ordered(List.of(queueNew(village, definition, 1, site, origin, rotation, network,
			otherFootprints(village, List.of()), terrain, PathPlan.NONE)));
	}

	public static int buildPaid(Village village, BuildingDefinition definition, PlacedTemplate site, Pos origin,
			int rotation, Set<Pos> network, TerrainView terrain) {
		queueNew(village, definition, 1, site, origin, rotation, network, otherFootprints(village, List.of()), terrain,
			PathPlan.NONE);
		return village.constructionQueue.getLast().target.id();
	}

	private static int queueNew(Village village, BuildingDefinition definition, int level, PlacedTemplate site, Pos origin,
			int rotation, Set<Pos> network, Set<Pos> protectedArea, TerrainView terrain, PathPlan path) {
		List<WorkItem> items = new ArrayList<>(PathWork.of(path, terrain));
		items.addAll(ConstructionPlanner.planNew(
			site.blocks(), site.footprint(), definition.buffer(), origin.y(), network, protectedArea, terrain));
		village.paths.addAll(path.blocks());
		LevelDefinition levelDefinition = definition.levels().get(level - 1);
		Effects effects = levelDefinition.effects();
		Building target = new Building(village.newId(), definition.id(), level, origin, rotation, site.footprint(),
			effects.beds(), effects.jobSlots(), levelDefinition.template());
		ConstructionJob job = new ConstructionJob(village.newId(), ConstructionJob.Type.BUILD, target, effects, items,
			levelDefinition.cost());
		village.constructionQueue.add(job);
		village.log(definition.id() + " ordered");
		return job.id;
	}

	public static Result upgrade(Village village, Building building, BuildingDefinition definition, PlacedTemplate from,
			PlacedTemplate to, TerrainView terrain, Set<Pos> network, Collection<Village> allVillages,
			SimConfig config, RailNetwork rail) {
		Pos targetOrigin = building.definitionId().equals(Building.TOWN_SQUARE)
			? shiftedOrigin(building.origin(), from.footprint(), to.footprint())
			: building.origin();
		return upgrade(village, village, building, definition, from, to, targetOrigin, terrain, network, allVillages, rail);
	}

	public static Pos upgradeOrigin(Building building, Template from, Template to) {
		boolean keepsItsCorner = building.definitionId().equals(Building.TRAIN_STATION);
		return keepsItsCorner ? building.origin()
			: building.origin().offset(from.entrance().x() - to.entrance().x(), 0, from.entrance().z() - to.entrance().z());
	}

	public static Result upgrade(Village village, Village funds, Building building, BuildingDefinition definition,
			PlacedTemplate from, PlacedTemplate to, Pos targetOrigin, TerrainView terrain, Set<Pos> network, Collection<Village> allVillages,
			RailNetwork rail) {
		if (building.level() >= definition.levels().size()) {
			return new Rejected(List.of(Invalid.NOT_UPGRADABLE));
		}
		List<Invalid> problems = new ArrayList<>();
		if (RailRules.stationBusy(rail, village.id, building.id())) {
			problems.add(Invalid.STATION_BUSY);
		}
		problems.addAll(PlacementValidator.validateUpgrade(village, funds, building, definition, to.footprint(),
			to.entrance(), network, allVillages));
		if (!problems.isEmpty()) {
			return new Rejected(problems);
		}
		LevelDefinition next = definition.levels().get(building.level());
		payLevel(funds, next);

		List<WorkItem> items = ConstructionPlanner.planUpgrade(from.blocks(), to.blocks(), to.footprint(),
			from.footprint(), definition.buffer(), targetOrigin.y(), network,
			otherFootprints(village, List.of(building)), terrain);
		Effects effects = next.effects();
		Building target = new Building(building.id(), definition.id(), building.level() + 1, targetOrigin,
			building.rotation(), to.footprint(), effects.beds(), effects.jobSlots(), next.template());
		ConstructionJob job = new ConstructionJob(village.newId(), ConstructionJob.Type.UPGRADE, target, effects, items,
			next.cost());
		village.constructionQueue.add(job);
		village.log(definition.id() + " upgrade ordered");
		return new Ordered(List.of(job.id));
	}

	public static Result demolish(Village village, Building building, StandingBlocks blocks, SimConfig config,
			RailNetwork rail) {
		return demolish(village, village, building, blocks, config, rail);
	}

	public static Result demolish(Village village, Village funds, Building building, StandingBlocks blocks,
			SimConfig config, RailNetwork rail) {
		List<Invalid> problems = new ArrayList<>();
		if (RailRules.stationBusy(rail, village.id, building.id())) {
			problems.add(Invalid.STATION_BUSY);
		}
		if (village.constructionQueue.stream().anyMatch(j -> j.target.id() == building.id())) {
			problems.add(Invalid.BUSY);
		}
		if (funds.treasury.balance() < config.demolitionCoins()) {
			problems.add(Invalid.CANNOT_AFFORD);
		}
		if (!problems.isEmpty()) {
			return new Rejected(problems);
		}
		return new Ordered(List.of(queueDemolition(village, funds, building, blocks, config)));
	}

	private static int queueDemolition(Village village, Village funds, Building building, StandingBlocks blocks,
			SimConfig config) {
		funds.treasury.withdraw(config.demolitionCoins());
		village.approval.set(village.approval.value() - config.demolitionApprovalDrop());
		village.approval.addEvent("demolition", config.demolitionApprovalEvent(), config);
		ConstructionJob job = new ConstructionJob(village.newId(), ConstructionJob.Type.DEMOLISH, building, Effects.NONE,
			ConstructionPlanner.planDemolition(blocks, config.demolitionRefund()));
		village.constructionQueue.add(job);
		village.log(building.definitionId() + " demolition ordered");
		return job.id;
	}

	private static Pos shiftedOrigin(Pos origin, Set<Pos> from, Set<Pos> to) {
		if (from.isEmpty() || to.isEmpty()) {
			return origin;
		}
		int dx = to.stream().mapToInt(Pos::x).min().orElse(0) - from.stream().mapToInt(Pos::x).min().orElse(0);
		int dz = to.stream().mapToInt(Pos::z).min().orElse(0) - from.stream().mapToInt(Pos::z).min().orElse(0);
		return origin.offset(dx, 0, dz);
	}

	private static void payLevel(Village village, LevelDefinition level) {
		if (!Cost.payAll(level.cost(), village)) {
			throw new IllegalStateException("level cost changed while ordering: " + level.template());
		}
	}

	private static boolean canAffordAfterDemolition(Village funds, LevelDefinition level, List<Building> overlapped,
			SimConfig config) {
		if (overlapped.isEmpty()) {
			return true;
		}
		Village probe = funds.copy();
		return probe.treasury.withdraw(config.demolitionCoins() * overlapped.size())
			&& Cost.canPayAll(level.cost(), probe);
	}

	private static Set<Pos> otherFootprints(Village village, List<Building> excluded) {
		Set<Pos> footprints = new HashSet<>();
		for (Building b : village.buildings) {
			if (excluded.stream().noneMatch(e -> e.id() == b.id())) {
				footprints.addAll(b.footprint());
			}
		}
		return footprints;
	}
}
