package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.RoadPlan;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.Part;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;

final class RoadChecks {
	private static final int CELLS = 1;
	private static final int FREE = 2;

	private RoadChecks() {
	}

	static void register() {
		WorldgenCheck.register("roadIsWalkable", RoadChecks::walkable);
	}

	private static void walkable(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		for (int cellX = -CELLS; cellX <= 0; cellX++) {
			for (int cellZ = -CELLS; cellZ <= 0; cellZ++) {
				world.sites().inCell(cellX, cellZ);
			}
		}
		long start = System.nanoTime();
		List<RoadPlan> roads = new ArrayList<>();
		for (int cellX = -CELLS; cellX <= 0; cellX++) {
			for (int cellZ = -CELLS; cellZ <= 0; cellZ++) {
				List<RoadPlan> plans = world.roads(cellX, cellZ);
				context.note(world.sites().inCell(cellX, cellZ).size() + " settlements and " + plans.size() + " roads in cell "
					+ cellX + " " + cellZ);
				roads.addAll(plans);
			}
		}
		context.note("the plans took " + (System.nanoTime() - start) / 1_000_000 + " ms");
		Comparator<RoadPlan> length = Comparator.comparingInt(road -> road.line().size());
		Stream.concat(
			Stream.of(false, true).flatMap(bridge -> roads.stream().filter(road -> hasBridge(road) == bridge).min(length).stream()),
			Stream.of(Comparator.comparingInt(RoadChecks::climb), Comparator.comparingLong(RoadChecks::tunnelLength))
				.flatMap(most -> roads.stream().max(most).stream()))
			.distinct().forEach(road -> check(context, road));
		if (roads.isEmpty() == world.settlementRoads()) {
			context.fail(roads.size() + " roads, but settlementRoads is " + world.settlementRoads());
		}
	}

	private static int climb(RoadPlan road) {
		IntSummaryStatistics heights = road.line().stream().mapToInt(RoadColumn::y).summaryStatistics();
		return heights.getMax() - heights.getMin();
	}

	private static long tunnelLength(RoadPlan road) {
		return road.line().stream().filter(RoadColumn::tunnel).count();
	}

	private static boolean hasBridge(RoadPlan road) {
		return road.columns().stream().anyMatch(RoadColumn::bridge);
	}

	private static void check(CheckContext context, RoadPlan road) {
		ServerLevel level = context.level();
		context.generate(level, road.columns().stream()
			.map(column -> ChunkPos.containing(new BlockPos(column.x(), 0, column.z()))).distinct().toList());
		Problems problems = new Problems();
		for (RoadColumn column : road.columns()) {
			if (column.part() == Part.TUNNEL_WALL) {
				continue;
			}
			BlockPos pos = new BlockPos(column.x(), column.y(), column.z());
			BlockState surface = level.getBlockState(pos);
			boolean correct = column.bridge() ? surface.is(Blocks.OAK_PLANKS)
				: surface.is(Blocks.DIRT_PATH) || surface.is(Blocks.SMOOTH_SANDSTONE);
			if (!correct) {
				problems.accept(surface + " in " + column);
			}
			if (column.part() == Part.RAIL) {
				BlockState fence = level.getBlockState(pos.above());
				if (!fence.is(BlockTags.WOODEN_FENCES)) {
					problems.accept("no fence in " + column);
				} else if (level.getBlockState(pos.above().east()).is(BlockTags.WOODEN_FENCES)
						&& !fence.getValue(CrossCollisionBlock.EAST)) {
					problems.accept("a loose fence in " + column);
				}
				continue;
			}
			for (int dy = 1; dy <= FREE; dy++) {
				BlockState above = level.getBlockState(pos.above(dy));
				if (!above.getCollisionShape(level, pos.above(dy)).isEmpty() || !above.getFluidState().isEmpty()) {
					problems.accept(above + " above " + column);
				}
			}
		}
		problems.report(context, road.from().text() + " to " + road.to().text() + ", " + road.line().size() + " blocks, "
			+ climb(road) + " blocks of climb, " + road.columns().stream().filter(RoadColumn::bridge).count() + " bridge columns, "
			+ tunnelLength(road) + " blocks of tunnel, near "
			+ road.line().get(road.line().size() / 2));
	}
}
