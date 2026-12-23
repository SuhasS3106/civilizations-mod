package io.github.suhass3106.civilizations.worldgen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

final class HeightChecks {
	private static final int POINTS_ACROSS = 90;
	private static final int STEP = 208;

	private HeightChecks() {
	}

	static void register() {
		WorldgenCheck.register("heightsMatchTheFullColumn", HeightChecks::match);
	}

	private static void match(CheckContext context) {
		ServerLevel level = context.level();
		NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
		RandomState state = level.getChunkSource().randomState();
		GeneratorSampler sampler = new GeneratorSampler(generator, level, state);
		List<BlockPos> points = points();
		ServerLevel natural = context.natural();
		NoiseBasedChunkGenerator naturalGenerator = (NoiseBasedChunkGenerator) natural.getChunkSource().getGenerator();
		RandomState naturalState = natural.getChunkSource().randomState();
		points.stream().limit(POINTS_ACROSS).forEach(point -> fullColumn(naturalGenerator, natural, naturalState, point));

		long start = System.nanoTime();
		List<Integer> fast = points.stream().map(point -> sampler.naturalY(point.getX(), point.getZ())).toList();
		long fastNanos = System.nanoTime() - start;
		start = System.nanoTime();
		List<Integer> full = points.stream().map(point -> fullColumn(naturalGenerator, natural, naturalState, point))
			.toList();
		long fullNanos = System.nanoTime() - start;

		context.note(String.format("%d heights: %.3f ms each, a full column takes %.3f ms", points.size(),
			fastNanos / 1e6 / points.size(), fullNanos / 1e6 / points.size()));
		for (int index = 0; index < points.size(); index++) {
			if (!fast.get(index).equals(full.get(index))) {
				context.fail(points.get(index) + ": " + fast.get(index) + ", the full column gives " + full.get(index));
			}
		}
	}

	private static List<BlockPos> points() {
		List<BlockPos> points = new ArrayList<>();
		for (int x = 0; x < POINTS_ACROSS; x++) {
			for (int z = 0; z < POINTS_ACROSS; z++) {
				points.add(new BlockPos((x - POINTS_ACROSS / 2) * STEP, 0, (z - POINTS_ACROSS / 2) * STEP));
			}
		}
		return points;
	}

	private static int fullColumn(NoiseBasedChunkGenerator generator, ServerLevel level, RandomState state, BlockPos at) {
		return generator.getBaseHeight(at.getX(), at.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, state) - 1;
	}
}
