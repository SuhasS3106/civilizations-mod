package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.ContainerLoot;
import io.github.suhass3106.civilizations.construction.SquareWaystone;
import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.rail.NoiseTerrainProbe;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

final class SettlementChecks {
	private static final int VILLAGE_SEARCH_CHUNKS = 100;
	private static final int SEARCH_CELLS = 6;
	private static final int HEADROOM = 3;
	private static final int TREE_HEIGHT = 20;
	private static final int TIMED_DISTANCE = 4000;
	private static final int WARM_UP_RADIUS = 47;
	private static final int TIMED_RADIUS = 87;
	private static final double MAX_INCREASE = 0.25;
	private static final long RICH = 100_000;

	private static final Map<Boolean, SettlementPlan> GENERATED = new HashMap<>();

	private interface SettlementCheck {
		void check(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems);
	}

	private SettlementChecks() {
	}

	static void register() {
		WorldgenCheck.register("noVanillaVillage", SettlementChecks::noVanillaVillage);
		WorldgenCheck.register("railProbeSeesThePad", SettlementChecks::railProbeSeesThePad);
		onSettlements("settlementMatchesItsPlan", SettlementChecks::matchesItsPlan);
		onSettlements("settlementContainersHaveLoot", SettlementChecks::containersHaveLoot);
		onSettlements("squareCentreFollowsTheInstalledMods", SettlementChecks::squareCentre);
		onSettlements("noNaturalTreeInAPlot", SettlementChecks::noNaturalTree);
		onSettlements("streetsFormOneNetwork", SettlementChecks::oneNetwork);
		onSettlements("houseFitsBesideAStreet", SettlementChecks::houseFits);
		onSettlements("noFluidOnStreets", SettlementChecks::dryStreets);
		WorldgenCheck.register("generationTime", SettlementChecks::generationTime);
	}

	private static void onSettlements(String name, SettlementCheck check) {
		WorldgenCheck.register(name, context -> {
			for (boolean capital : new boolean[] {false, true}) {
				SettlementPlan plan = GENERATED.computeIfAbsent(capital, key -> generate(context, capital));
				Problems problems = new Problems();
				check.check(context.level(), plan(context), plan, problems);
				problems.report(context, plan.site().toString());
			}
		});
	}

	private static SettlementPlan generate(CheckContext context, boolean capital) {
		SettlementPlan plan = plan(context).settlement(site(context, capital, 0, 0).key());
		List<ChunkPos> chunks = new ArrayList<>(chunks(plan));
		Collections.shuffle(chunks, new Random(plan.site().seed()));
		context.generate(context.level(), chunks);
		return plan;
	}

	private static List<ChunkPos> chunks(SettlementPlan plan) {
		GroundPad pad = plan.site().pad();
		return CheckContext.chunks(pad.centreX(), pad.centreZ(), pad.halfX());
	}

	private static WorldPlan plan(CheckContext context) {
		return WorldPlan.of(context.level()).orElseThrow(() -> new IllegalStateException("The overworld has no plan"));
	}

	static SettlementSite site(CheckContext context, boolean capital, int x, int z) {
		return plan(context).sites().nearest(x, z, SEARCH_CELLS, site -> site.capital() == capital)
			.orElseThrow(() -> new IllegalStateException("No settlement near " + x + " " + z));
	}

	private static void railProbeSeesThePad(CheckContext context) {
		for (boolean capital : new boolean[] {false, true}) {
			SettlementSite site = site(context, capital, 0, 0);
			int groundY = new NoiseTerrainProbe(context.level()).groundY(site.x() + 60, site.z() - 60);
			if (groundY != site.surfaceY() + 1) {
				context.fail(site + " has the ground at " + groundY);
			}
		}
	}

	private static void noVanillaVillage(CheckContext context) {
		BlockPos village = context.level().findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO,
			VILLAGE_SEARCH_CHUNKS, false);
		if (village != null) {
			context.fail("a village at " + village.toShortString());
		}
	}

	private static void matchesItsPlan(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		for (ChunkPos chunk : chunks(plan)) {
			PlanBlocks.blocks(plan, world.shapes(), chunk).forEach((pos, block) -> {
				BlockPos at = Positions.toBlockPos(pos);
				BlockState wanted = NeighbourShapes.shaped(BlockStrings.parse(block).orElseThrow(), level, at);
				BlockState found = level.getBlockState(at);
				boolean snowed = wanted.is(Blocks.GRASS_BLOCK) && found.is(Blocks.GRASS_BLOCK)
					|| wanted.is(Blocks.WATER) && found.is(Blocks.ICE);
				if (found != wanted && !snowed) {
					problems.accept(found + " and not " + wanted + " at " + pos + " beside " + beside(level, at));
				}
			});
		}
	}

	private static void containersHaveLoot(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		int found = 0;
		for (PlanBlocks.Part part : PlanBlocks.parts(plan, world.shapes())) {
			Pos origin = part.origin();
			for (Pos place : ContainerLoot.places(part.template().blocks()).toList()) {
				BlockPos at = Positions.toBlockPos(place.offset(origin.x(), origin.y(), origin.z()));
				boolean hasLoot = level.getBlockEntity(at) instanceof RandomizableContainer container
					&& ContainerLoot.table(part.template().id()).orElseThrow().equals(container.getLootTable())
					&& !container.isEmpty();
				if (!hasLoot) {
					problems.accept("no loot of " + part.template().id() + " at " + at.toShortString());
				}
				found++;
			}
		}
		if (found == 0) {
			problems.accept("no containers in the settlement");
		}
	}

	private static void squareCentre(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		BlockPos centre = Positions.toBlockPos(plan.bell());
		boolean withWaystone = SquareWaystone.isAvailable();
		BlockPos bell = withWaystone ? centre.north(2) : centre;
		if (!level.getBlockState(bell).is(Blocks.BELL)) {
			problems.accept("no bell at " + bell.toShortString() + " but " + level.getBlockState(bell));
		}
		for (BlockPos half : List.of(centre, centre.below())) {
			BlockState found = level.getBlockState(half);
			boolean isWaystone = SquareWaystone.isWaystone(BlockStrings.of(found)) && level.getBlockEntity(half) != null;
			if (isWaystone != withWaystone) {
				problems.accept(found + " at " + half.toShortString() + ", with Waystones: " + withWaystone);
			}
		}
	}

	private static String beside(ServerLevel level, BlockPos at) {
		StringBuilder text = new StringBuilder();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			text.append(side.getName()).append('=').append(level.getBlockState(at.relative(side)).getBlock()).append(' ');
		}
		return text.toString().trim();
	}

	private static void noNaturalTree(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		Map<Pos, String> wanted = new HashMap<>();
		chunks(plan).forEach(chunk -> wanted.putAll(PlanBlocks.blocks(plan, world.shapes(), chunk)));
		for (Plot plot : plan.plots()) {
			for (Pos column : world.shapes().get(plot.templateId(), plot.rotation()).footprint()) {
				for (int dy = 1; dy <= TREE_HEIGHT; dy++) {
					Pos pos = plot.origin().offset(column.x(), dy, column.z());
					BlockState state = level.getBlockState(Positions.toBlockPos(pos));
					if ((state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) && !wanted.containsKey(pos)) {
						problems.accept(state + " at " + pos + " in " + plot);
					}
				}
			}
		}
	}

	private static void oneNetwork(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		Set<Pos> network = network(level, settled(level, world, plan));
		for (Plot plot : plan.plots()) {
			Template template = world.shapes().get(plot.templateId(), plot.rotation());
			Pos entrance = template.entrance().offset(plot.origin().x(), plot.origin().y(), plot.origin().z());
			if (!RoadNetwork.touches(entrance, network)) {
				problems.accept("no street at " + entrance + " of " + plot);
			}
		}
	}

	private static void houseFits(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		CivServer civ = CivServer.get(level.getServer());
		Village village = settled(level, world, plan);
		village.treasury.deposit(RICH);
		BuildingDefinition house = civ.definitions().get(Building.HOUSE).orElseThrow();
		LevelDefinition first = house.levels().getFirst();
		List<Template> rotations = new ArrayList<>();
		for (int rotation = 0; rotation < 4; rotation++) {
			rotations.add(civ.templates().get(first.template(), rotation).orElseThrow());
		}
		if (SiteSearch.find(village, first, house.buffer(), rotations, network(level, village),
				civ.config().growthSiteTries()).isEmpty()) {
			problems.accept("no place for a house");
		}
	}

	private static Set<Pos> network(ServerLevel level, Village village) {
		return new WorldRoads(Set.copyOf(CivilizationsMod.CONFIG.pathBlocks())).network(level, village);
	}

	private static Village settled(ServerLevel level, WorldPlan world, SettlementPlan plan) {
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = new CivWorldState();
		Founding.found(state, List.of(plan), world.shapes(), plot -> civ.definitions().get(plot.definitionId())
			.flatMap(definition -> definition.level(plot.level())).orElseThrow(), civ.config());
		return state.villages.getFirst();
	}

	private static void dryStreets(ServerLevel level, WorldPlan world, SettlementPlan plan, Problems problems) {
		for (Street street : plan.streets()) {
			BlockPos.betweenClosed(street.minX(), plan.site().surfaceY(), street.minZ(),
				street.maxX(), plan.site().surfaceY() + HEADROOM, street.maxZ()).forEach(pos -> {
					if (!level.getFluidState(pos).isEmpty()) {
						problems.accept(level.getBlockState(pos) + " at " + pos.toShortString());
					}
				});
		}
	}

	private static void generationTime(CheckContext context) {
		SettlementSite warmUp = site(context, false, 0, TIMED_DISTANCE);
		time(context.natural(), context, warmUp, WARM_UP_RADIUS);
		time(context.level(), context, warmUp, WARM_UP_RADIUS);
		SettlementSite village = site(context, false, -TIMED_DISTANCE, 0);
		SettlementSite capital = site(context, true, TIMED_DISTANCE, 0);
		long planStart = System.nanoTime();
		plan(context).settlement(village.key());
		plan(context).settlement(capital.key());
		context.note("two plans in " + (System.nanoTime() - planStart) / 1_000_000 + " ms");
		for (SettlementSite site : List.of(village, capital)) {
			long roadStart = System.nanoTime();
			int roads = plan(context).roads(site.key().cellX(), site.key().cellZ()).size();
			context.note(roads + " roads in " + (System.nanoTime() - roadStart) / 1_000_000 + " ms");
		}
		long natural = time(context.natural(), context, village, TIMED_RADIUS);
		long settled = time(context.level(), context, village, TIMED_RADIUS);
		settled += time(context.level(), context, capital, TIMED_RADIUS);
		natural += time(context.natural(), context, capital, TIMED_RADIUS);
		double increase = (double) settled / natural - 1;
		context.note("with settlements " + settled / 1_000_000 + " ms, without " + natural / 1_000_000
			+ " ms, increase " + Math.round(increase * 100) + " percent");
		if (increase > MAX_INCREASE) {
			context.fail("the increase is more than 25 percent");
		}
	}

	private static long time(ServerLevel level, CheckContext context, SettlementSite site, int radius) {
		long start = System.nanoTime();
		context.generate(level, site.x(), site.z(), radius);
		return System.nanoTime() - start;
	}
}
