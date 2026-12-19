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
	private static final int EDGE = 4;
	private static final int MAX_STEP = 2;
	private static final int MAX_BARE_COLUMNS = 6;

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
	}

	private interface PadCheck {
		void check(ServerLevel level, GroundPad pad, Consumer<String> problems);
	}

	private static void onPads(String name, List<Role> roles, PadCheck check) {
		WorldgenCheck.register(name, context -> {
			for (Role role : roles) {
				GroundPad pad = pad(context, role);
				context.generate(context.pads(), pad.centreX(), pad.centreZ(), pad.halfX() + EDGE);
				Problems problems = new Problems();
				check.check(context.pads(), pad, problems);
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
			pads = PadSites.plan(context.pads());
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
		Problems bare = new Problems();
		forEachColumn(pad, 0, (x, z) -> {
			BlockState top = level.getBlockState(new BlockPos(x, pad.surfaceY(), z));
			if (!top.is(WorldTerrain.NATURAL_GROUND) || top.is(Blocks.STONE) || top.is(Blocks.DEEPSLATE)) {
				bare.accept(top + " at " + x + " " + z);
			}
		});
		if (bare.count > MAX_BARE_COLUMNS) {
			problems.accept(bare.count + " columns without grass, first: " + bare.first);
		}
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
