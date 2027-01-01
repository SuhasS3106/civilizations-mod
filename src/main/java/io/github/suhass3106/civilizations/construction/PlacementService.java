package io.github.suhass3106.civilizations.construction;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.rail.StationPorts;
import io.github.suhass3106.civilizations.realm.CampClaims;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Blocker;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailReservations;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public final class PlacementService {
	public record Evaluation(Village village, Village funds, BlockPos origin, PlacedTemplate site,
			List<Invalid> problems, List<Building> overlapped, List<Cost> levelCost, List<Pos> trackBoxes,
			List<Blocker> trackBlockers, Optional<ClaimRefusal> claimRefusal, Optional<CampClaims.Plan> claim,
			PathPlan path) {
		private Evaluation with(List<Invalid> newProblems, boolean surveying, PathPlan newPath) {
			return new Evaluation(village, funds, origin, site, newProblems, overlapped, levelCost, trackBoxes,
				trackBlockers, surveying ? Optional.of(ClaimRefusal.SURVEYING) : claimRefusal, claim, newPath);
		}
	}

	private PlacementService() {
	}

	public static Either<String, Evaluation> evaluate(ServerPlayer player, String definitionId, int level, BlockPos aimed,
			int rotation, boolean demolishConfirmed) {
		if (!(player.level() instanceof ServerLevel serverLevel) || serverLevel.dimension() != Level.OVERWORLD) {
			return Either.left("you can only build in the overworld");
		}
		CivServer civ = CivServer.get(serverLevel.getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		Optional<Kingdom> kingdom = Roles.kingdomOf(civ.state(), ref);
		if (kingdom.isEmpty()) {
			return Either.left("you rule no village");
		}
		if (!Rights.has(civ.state(), kingdom.get().id, ref, Right.BUILD)) {
			return Either.left("you do not have the right to build");
		}
		Pos aimedPos = Positions.toPos(aimed);
		Optional<BuildingDefinition> wanted = civ.definitions().get(definitionId);
		Optional<Village> ruled = kingdom.get().villageIds.stream()
			.map(id -> Villages.byId(civ.state(), id))
			.flatMap(Optional::stream)
			.filter(v -> wanted.filter(definition -> !definition.canStandIn(v.kind)).isEmpty())
			.min(Comparator.<Village>comparingDouble(v -> v.centre.horizontalDistance(aimedPos))
				.thenComparingInt(v -> v.id));
		if (ruled.isEmpty()) {
			return Either.left("you rule no village");
		}
		boolean waterside = wanted.flatMap(BuildingDefinition::waterside).isPresent();
		Village village = waterside ? townOfTheDock(civ, kingdom.get(), ruled.get(), aimedPos) : ruled.get();
		Optional<BuildingDefinition> definition = civ.definitionFor(village, definitionId);
		if (definition.isEmpty() || level < 1 || level > definition.get().levels().size()) {
			return Either.left("unknown building " + definitionId + " level " + level);
		}
		LevelDefinition levelDefinition = definition.get().levels().get(level - 1);
		Optional<Template> template = civ.templates().get(levelDefinition.template(), rotation);
		if (template.isEmpty()) {
			return Either.left("template " + levelDefinition.template() + " is missing");
		}
		BlockPos origin = DockGround.origin(serverLevel, definition.get(), template.get().footprint(), rotation, aimed);
		PlacedTemplate site = template.get().at(Positions.toPos(origin));
		if (!loaded(serverLevel, site.footprint(), definition.get().buffer())) {
			return Either.left("the building site is not loaded");
		}
		Set<Pos> network = civ.roads().network(serverLevel, village);
		List<Village> ruledVillages = kingdom.get().villageIds.stream().map(id -> Villages.byId(civ.state(), id)).flatMap(Optional::stream).toList();
		List<Village> foreign = civ.state().villages.stream().filter(v -> !ruledVillages.contains(v)).toList();
		Village funds = Claims.payer(civ.state(), village).orElse(village);
		List<Invalid> found = PlacementValidator.explainForeignSite(
			PlacementValidator.validate(village, funds, levelDefinition, site.footprint(), site.entrance(), network,
				definition.get().buffer(), demolishConfirmed, definition.get().reach(village, civ.config())),
			village, foreign, Positions.toPos(origin));
		if (definition.get().isCamp() && found.contains(Invalid.OUTSIDE_RADIUS)
				&& !CampClaims.isOnLandOf(serverLevel, civ, village, site.entrance())) {
			return Either.right(withClaim(serverLevel, civ, new PlayerRef(player.getUUID()), funds, definition.get(), levelDefinition, origin, site));
		}
		List<Invalid> problems = new ArrayList<>(found);
		if (PlacementValidator.overlapsOtherVillage(village, civ.state().villages, site.footprint(),
				definition.get().buffer())) {
			problems.add(Invalid.OTHER_VILLAGE);
		}
		if (RailReservations.blocked(civ.state().rail, site.footprint(), village.id, RailEdge.NONE)) {
			problems.add(Invalid.RAIL_RESERVED);
		}
		if (DockGround.isDry(serverLevel, definition.get(), site.footprint(), rotation)) {
			problems.add(Invalid.NO_DEEP_WATER);
		}
		List<Pos> trackBoxes = List.of();
		List<Blocker> trackBlockers = List.of();
		if (definition.get().isStation()) {
			List<Set<Pos>> strips = stationThroatStrips(civ, definition.get(), rotation, origin);
			Set<Pos> throat = new HashSet<>();
			strips.forEach(throat::addAll);
			for (Invalid problem : PlacementValidator.validateThroat(village, civ.state().villages, civ.state().rail,
					throat)) {
				if (!problems.contains(problem)) {
					problems.add(problem);
				}
			}
			trackBoxes = strips.stream().flatMap(strip -> corners(strip).stream()).toList();
			trackBlockers = PlacementValidator.throatBlockers(village, civ.state().villages, throat);
		}
		List<Building> overlapped = overlapping(village, site.footprint());
		if (overlapped.stream().anyMatch(b -> RailRules.stationBusy(civ.state().rail, village.id, b.id()))
				&& !problems.contains(Invalid.STATION_BUSY)) {
			problems.add(Invalid.STATION_BUSY);
		}
		if (waterside) {
			problems.replaceAll(problem -> problem == Invalid.OUTSIDE_RADIUS ? Invalid.TOO_FAR : problem);
		} else if (Complexes.isComplex(village) && overlapped.isEmpty() && PlacementValidator.isTooSteep(
				site.footprint(), new WorldTerrain(serverLevel), civ.config().complex().maxHeightDifference())) {
			problems.add(Invalid.TOO_STEEP);
		}
		Evaluation evaluation = new Evaluation(village, funds, origin, site, problems, overlapped,
			levelDefinition.cost(), trackBoxes, trackBlockers, Optional.empty(), Optional.empty(), PathPlan.NONE);
		return Either.right(getsAPath(village, definition.get()) ? withPath(serverLevel, civ, evaluation, network)
			: evaluation);
	}

	private static boolean getsAPath(Village village, BuildingDefinition definition) {
		return definition.waterside().isPresent() || Complexes.isComplex(village);
	}

	private static Village townOfTheDock(CivServer civ, Kingdom kingdom, Village nearest, Pos aimed) {
		if (nearest.centre.horizontalDistance(aimed) <= nearest.buildRadius) {
			return nearest;
		}
		return kingdom.villageIds.stream()
			.map(id -> Villages.byId(civ.state(), id))
			.flatMap(Optional::stream)
			.filter(village -> village.kind == VillageKind.SETTLEMENT)
			.min(Comparator.<Village>comparingDouble(v -> v.centre.horizontalDistance(aimed)).thenComparingInt(v -> v.id))
			.orElse(nearest);
	}

	private static Evaluation withPath(ServerLevel level, CivServer civ, Evaluation evaluation, Set<Pos> network) {
		List<Invalid> problems = new ArrayList<>(evaluation.problems());
		problems.remove(Invalid.NOT_ON_ROAD);
		if (problems.stream().anyMatch(problem -> problem != Invalid.CANNOT_AFFORD && problem != Invalid.REQUIREMENTS)) {
			return evaluation.with(problems, false, PathPlan.NONE);
		}
		DockPaths.Answer answer = DockPaths.plan(level, civ, evaluation.village(), evaluation.site(), network);
		answer.problem().ifPresent(problems::add);
		boolean waits = answer.surveying() || answer.path().isEmpty() && answer.missesChunks()
			&& WorldRoads.loadScanArea(level, evaluation.village());
		return evaluation.with(problems, waits, answer.path());
	}

	private static Evaluation withClaim(ServerLevel level, CivServer civ, PlayerRef player, Village parent,
			BuildingDefinition definition, LevelDefinition levelDefinition, BlockPos origin, PlacedTemplate site) {
		return CampClaims.plan(level, civ, player, parent, definition, site).map(
			refusal -> new Evaluation(parent, parent, origin, site, List.of(Invalid.NEEDS_OUTPOST), List.of(),
				levelDefinition.cost(), List.of(), List.of(), Optional.of(refusal), Optional.empty(), PathPlan.NONE),
			plan -> {
				List<Cost> total = Claims.withOutpost(levelDefinition.cost());
				LevelDefinition both = new LevelDefinition(levelDefinition.template(), levelDefinition.variants(), total,
					levelDefinition.requires(), levelDefinition.effects());
				List<Invalid> problems = new ArrayList<>(PlacementValidator.validate(plan.emptyOutpost(), parent, both,
					site.footprint(), site.entrance(), plan.ground().track(), definition.buffer(), false));
				if (PlacementValidator.overlapsOtherVillage(plan.emptyOutpost(), civ.state().villages, site.footprint(),
						definition.buffer())) {
					problems.add(Invalid.OTHER_VILLAGE);
				}
				if (RailReservations.blocked(civ.state().rail, site.footprint(), plan.emptyOutpost().id, RailEdge.NONE)) {
					problems.add(Invalid.RAIL_RESERVED);
				}
				return new Evaluation(parent, parent, origin, site, problems, List.of(), total, List.of(), List.of(),
					Optional.empty(), Optional.of(plan), PathPlan.NONE);
			});
	}

	public static List<Pos> corners(Set<Pos> columns) {
		return List.of(
			new Pos(columns.stream().mapToInt(Pos::x).min().orElse(0), 0, columns.stream().mapToInt(Pos::z).min().orElse(0)),
			new Pos(columns.stream().mapToInt(Pos::x).max().orElse(0), 0, columns.stream().mapToInt(Pos::z).max().orElse(0)));
	}

	private static List<Set<Pos>> stationThroatStrips(CivServer civ, BuildingDefinition definition, int rotation,
			BlockPos origin) {
		var ports = StationPorts.gate(civ, definition, rotation, Positions.toPos(origin));
		return StationGeometry.junctions(ports).stream()
			.map(junction -> StationGeometry.reservedColumns(ports, junction))
			.filter(strip -> !strip.isEmpty()).toList();
	}


	public static Either<String, Integer> confirm(ServerPlayer player, String definitionId, int level, BlockPos aimed,
			int rotation, boolean demolishConfirmed) {
		Either<String, Evaluation> evaluated = evaluate(player, definitionId, level, aimed, rotation, demolishConfirmed);
		if (evaluated.left().isPresent()) {
			return Either.left(evaluated.left().get());
		}
		ServerLevel serverLevel = (ServerLevel) player.level();
		CivServer civ = CivServer.get(serverLevel.getServer());
		Evaluation evaluation = evaluated.right().get();
		if (!evaluation.problems().isEmpty()) {
			return Either.left(describeAll(evaluation.problems()));
		}
		BuildingDefinition definition = civ.definitionFor(evaluation.village(), definitionId).orElseThrow();
		if (!loaded(serverLevel, evaluation.site().footprint(), definition.buffer())) {
			return Either.left("the building site is not loaded");
		}
		if (evaluation.claim().isPresent()) {
			return CampClaims.start(serverLevel, civ, evaluation.claim().get(), definition, level, evaluation.site(),
					Positions.toPos(evaluation.origin()), rotation)
				.map(refusal -> Either.left(describe(Invalid.NEEDS_OUTPOST)), outpost -> {
					civ.markDirty();
					player.sendSystemMessage(Component.translatable("civilizations.claim.started", outpost.name,
						String.valueOf(outpost.centre.x()), String.valueOf(outpost.centre.z())));
					return Either.right(outpost.constructionQueue.size());
				});
		}
		ConstructionOrders.Result result = ConstructionOrders.build(evaluation.village(), evaluation.funds(), definition, level,
			evaluation.site(), Positions.toPos(evaluation.origin()), rotation, orderedRoads(serverLevel, civ, evaluation, definition),
			demolishConfirmed, building -> BuildingModels.blocks(serverLevel, building),
			new WorldTerrain(serverLevel), civ.config(), civ.state().rail, evaluation.path());
		return switch (result) {
			case ConstructionOrders.Ordered ordered -> {
				civ.markDirty();
				yield Either.right(ordered.jobIds().size());
			}
			case ConstructionOrders.Rejected rejected -> Either.left(describeAll(rejected.problems()));
		};
	}

	private static Set<Pos> orderedRoads(ServerLevel level, CivServer civ, Evaluation evaluation,
			BuildingDefinition definition) {
		Set<Pos> network = civ.roads().network(level, evaluation.village());
		return getsAPath(evaluation.village(), definition) ? DockPaths.withPlannedPaths(evaluation.village(), network) : network;
	}

	public static String describe(Invalid problem) {
		return switch (problem) {
			case OUTSIDE_RADIUS -> "the site is outside the build radius";
			case NOT_YOUR_VILLAGE -> "you do not rule this village";
			case OVERLAPS_JOB -> "the site overlaps a construction site";
			case REQUIREMENTS -> "the requirements of this building are not met";
			case NOT_ON_ROAD -> "the entrance of the building does not touch the village road";
			case OVERLAPS_BUILDING -> "the site overlaps a building";
			case CANNOT_AFFORD -> "the village does not have enough coins or goods";
			case OVERLAPS_CENTRE -> "the site is too close to the village bell";
			case NOT_UPGRADABLE -> "this building cannot be upgraded";
			case BUSY -> "a job already works on this building";
			case OTHER_VILLAGE -> "the site overlaps another village";
			case RAIL_RESERVED -> "the site is too close to the tracks of a train station";
			case STATION_BUSY -> "a train is at this station";
			case TRACKS_BLOCKED -> "the station tracks go through a building or a construction site";
			case NO_DEEP_WATER -> "the front of this building needs open water that is deep enough for ships";
			case NEEDS_OUTPOST -> "a camp outside a settlement needs an outpost, and you cannot start one here";
			case TOO_FAR -> "the site is too far from the town for its waterside buildings";
			case NO_PATH -> "no path can go from the entrance to a road of the town: water, a cliff, a building or"
				+ " the land of another kingdom is in the way";
			case FOREIGN_LAND -> "the site is on the land of another kingdom";
			case TOO_STEEP -> "the ground of the site is too steep to make flat";
		};
	}

	public static String describeAll(List<Invalid> problems) {
		return problems.stream().map(PlacementService::describe).collect(java.util.stream.Collectors.joining("; "));
	}

	private static List<Building> overlapping(Village village, Set<Pos> footprint) {
		Set<Pos> columns = new HashSet<>();
		footprint.forEach(p -> columns.add(new Pos(p.x(), 0, p.z())));
		return village.buildings.stream()
			.filter(b -> b.footprint().stream().anyMatch(p -> columns.contains(new Pos(p.x(), 0, p.z()))))
			.sorted(Comparator.comparingInt(Building::id))
			.toList();
	}

	public static boolean loaded(ServerLevel level, Set<Pos> footprint, int buffer) {
		if (footprint.isEmpty()) {
			return true;
		}
		int minX = footprint.stream().mapToInt(Pos::x).min().orElse(0) - buffer;
		int minZ = footprint.stream().mapToInt(Pos::z).min().orElse(0) - buffer;
		int maxX = footprint.stream().mapToInt(Pos::x).max().orElse(0) + buffer;
		int maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(0) + buffer;
		return LoadedLand.isLoaded(level, minX, minZ, maxX, maxZ);
	}
}
