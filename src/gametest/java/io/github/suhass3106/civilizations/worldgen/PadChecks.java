package io.github.suhass3106.civilizations.worldgen;

import com.google.common.base.Stopwatch;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.worldgen.PadSites.Role;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class PadChecks {
	private static final List<Role> GROUND_ROLES = List.of(Role.HILLS, Role.MOUNTAIN, Role.RIVER, Role.CAVE);
	private static final List<Role> TIMED_ROLES = List.of(Role.AREA_1, Role.AREA_2);
	private static final int EDGE = 4;
	private static final int MAX_STEP = 3;
	private static final int WARM_UP_RADIUS = 47;
	private static final int TIMED_RADIUS = 111;
	private static final int TIMED_CHUNKS = 2 * 14 * 14;
	private static final double MAX_INCREASE = 0.25;

	private static Map<Role, GroundPad> pads;

	private PadChecks() {
	}

	static void register() {
		onPads("padIsFlat", GROUND_ROLES, PadChecks::padIsFlat);
		onPads("padInAMountainHasGrassAndNoWater", List.of(Role.MOUNTAIN), PadChecks::padHasGrassAndNoFluid);
		onPads("padAtARiverIsDry", List.of(Role.RIVER), PadChecks::padIsDry);
		onPads("noCaveNearTheSurface", GROUND_ROLES, PadChecks::groundIsSolid);
		onPads("noTreeOnThePad", GROUND_ROLES, PadChecks::noTree);
		onPads("slopeStartsWithoutAWall", GROUND_ROLES, PadChecks::noWallAtTheEdge);
		WorldgenCheck.register("generationTime", PadChecks::generationTime);
	}

	private interface PadCheck {
		void check(ServerLevel level, GroundPad pad, Consumer<String> problems);
	}

	private static void onPads(String name, List<Role> roles, PadCheck check) {
		WorldgenCheck.register(name, context -> {
			for (Role role : roles) {
				GroundPad pad = pad(context, role);
				context.generate(pad.centreX(), pad.centreZ(), pad.halfX() + EDGE);
				Problems problems = new Problems();
				check.check(context.level(), pad, problems);
				if (problems.count > 0) {
					context.fail(role + " " + pad + ": " + problems.count + " problems, first: " + problems.first);
				} else {
					context.note(role + " " + pad + " is correct");
				}
			}
		});
	}

	private static GroundPad pad(CheckContext context, Role role) {
		if (pads == null) {
			Stopwatch watch = Stopwatch.createStarted();
			pads = PadSites.plan(context.level());
			context.note("found " + pads.keySet() + " in " + watch.elapsed(TimeUnit.MILLISECONDS) + " ms");
		}
		if (!pads.containsKey(role)) {
			throw new IllegalStateException("No site for " + role);
		}
		return pads.get(role);
	}

	private static void padIsFlat(ServerLevel level, GroundPad pad, Consumer<String> problems) {
		forEachColumn(pad, 0, (x, z) -> {
			int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
			if (top != pad.surfaceY()) {
				problems.accept("top " + top + " " + level.getBlockState(new BlockPos(x, top, z)) + " under "
					+ level.getBlockState(new BlockPos(x, top + 1, z)) + " at " + x + " " + z);
			}
		});
	}

	private static void padHasGrassAndNoFluid(ServerLevel level, GroundPad pad, Consumer<String> problems) {
		forEachColumn(pad, 0, (x, z) -> {
			BlockState top = level.getBlockState(new BlockPos(x, pad.surfaceY(), z));
			if (!top.is(WorldTerrain.NATURAL_GROUND) || top.is(Blocks.STONE) || top.is(Blocks.DEEPSLATE)) {
				problems.accept(top + " at " + x + " " + z);
			}
		});
		padIsDry(level, pad, problems);
	}

	private static void padIsDry(ServerLevel level, GroundPad pad, Consumer<String> problems) {
		forEachBlock(pad, -10, 8, pos -> {
			if (!level.getFluidState(pos).isEmpty()) {
				problems.accept(level.getBlockState(pos) + " at " + pos.toShortString());
			}
		});
	}

	private static void groundIsSolid(ServerLevel level, GroundPad pad, Consumer<String> problems) {
		forEachBlock(pad, -10, -1, pos -> {
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || !state.getFluidState().isEmpty()) {
				problems.accept(state + " at " + pos.toShortString());
			}
		});
	}

	private static void noTree(ServerLevel level, GroundPad pad, Consumer<String> problems) {
		forEachBlock(pad, 1, 40, pos -> {
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
				problems.accept(state + " at " + pos.toShortString());
			}
		});
	}

	private static void noWallAtTheEdge(ServerLevel level, GroundPad pad, Consumer<String> problems) {
		forEachColumn(pad, EDGE, (x, z) -> {
			int ground = groundY(level, x, z);
			int step = Math.max(Math.abs(ground - groundY(level, x + 1, z)), Math.abs(ground - groundY(level, x, z + 1)));
			if (step > MAX_STEP) {
				problems.accept("step of " + step + " from " + ground + " "
					+ level.getBlockState(new BlockPos(x, ground, z)) + " at " + x + " " + z);
			}
		});
	}

	private static int groundY(ServerLevel level, int x, int z) {
		int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
		while (isAboveGround(level.getBlockState(new BlockPos(x, y, z)))) {
			y--;
		}
		return y;
	}

	private static boolean isAboveGround(BlockState state) {
		return !state.blocksMotion() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
	}

	private static void generationTime(CheckContext context) {
		GroundPad warmUp = pad(context, Role.WARM_UP);
		time(context, context.natural(), warmUp, WARM_UP_RADIUS);
		time(context, context.level(), warmUp, WARM_UP_RADIUS);
		long shaped = 0;
		long natural = 0;
		for (Role role : TIMED_ROLES) {
			GroundPad pad = pad(context, role);
			boolean shapedFirst = role.ordinal() % 2 == 0;
			long first = time(context, shapedFirst ? context.level() : context.natural(), pad, TIMED_RADIUS);
			long second = time(context, shapedFirst ? context.natural() : context.level(), pad, TIMED_RADIUS);
			shaped += shapedFirst ? first : second;
			natural += shapedFirst ? second : first;
		}
		double increase = (double) shaped / natural - 1;
		context.note("with pads " + shaped / TIMED_CHUNKS / 1000 + " us for each chunk, without pads "
			+ natural / TIMED_CHUNKS / 1000 + " us, increase " + Math.round(increase * 100) + " percent");
		if (increase > MAX_INCREASE) {
			context.fail("the increase is more than 25 percent");
		}
	}

	private static long time(CheckContext context, ServerLevel level, GroundPad pad, int radius) {
		long start = System.nanoTime();
		context.generate(level, pad.centreX(), pad.centreZ(), radius);
		return System.nanoTime() - start;
	}

	private interface ColumnVisitor {
		void visit(int x, int z);
	}

	private static void forEachColumn(GroundPad pad, int margin, ColumnVisitor visitor) {
		IntStream.rangeClosed(pad.centreX() - pad.halfX() - margin, pad.centreX() + pad.halfX() + margin).forEach(x ->
			IntStream.rangeClosed(pad.centreZ() - pad.halfZ() - margin, pad.centreZ() + pad.halfZ() + margin)
				.forEach(z -> visitor.visit(x, z)));
	}

	private static void forEachBlock(GroundPad pad, int fromDepth, int toDepth, Consumer<BlockPos> visitor) {
		forEachColumn(pad, 0, (x, z) -> IntStream.rangeClosed(pad.surfaceY() + fromDepth, pad.surfaceY() + toDepth)
			.forEach(y -> visitor.accept(new BlockPos(x, y, z))));
	}

	private static final class Problems implements Consumer<String> {
		private int count;
		private String first;

		@Override
		public void accept(String problem) {
			if (count++ == 0) {
				first = problem;
			}
		}
	}
}
