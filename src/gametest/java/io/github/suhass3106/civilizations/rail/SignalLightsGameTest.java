package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.RailSignalBlock;
import io.github.suhass3106.civilizations.block.RailSignalBlock.Look;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.Signals;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SignalLightsGameTest {
	private static final int CHUNK_X = (TrainLine.FAR_X >> 4) + 200;
	private static final int UNKNOWN_TRAIN = 5_000_000;

	@GameTest(maxTicks = 200)
	public void aSignalShowsIfItsSectionIsFree(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		int chunkZ = base.getZ() >> 4;
		double x = CHUNK_X << 4;
		double z = (chunkZ << 4) + 8.5;
		double y = base.getY() + 4;
		RailNetwork network = TrainLine.civ(h).state().rail;
		RailEdge line = new RailEdge(network.newId(), EdgeKind.MAIN, -1, -1,
			List.of(CubicBezier3D.line(new Vec3d(x + 1, y, z), new Vec3d(x + 15, y, z))));
		line.status = EdgeStatus.ACTIVE;
		line.builtDistance = line.length();
		network.edges.add(line);
		level.setChunkForced(CHUNK_X, chunkZ, true);
		List<BlockPos> lamps = Signals.of(network, line).stream().map(signal -> Positions.toBlockPos(signal.lamp())).toList();
		TestCleanup.onFinish(h, () -> {
			network.releaseAll(UNKNOWN_TRAIN);
			network.edges.remove(line);
			lamps.forEach(lamp -> {
				for (int below = 0; below <= 5; below++) {
					if (level.getBlockState(lamp.below(below)).is(CivBlocks.RAIL_SIGNAL)) {
						level.setBlockAndUpdate(lamp.below(below), Blocks.AIR.defaultBlockState());
					}
				}
			});
			level.setChunkForced(CHUNK_X, chunkZ, false);
		});
		h.startSequence()
			.thenWaitUntil(() -> assertLooks(h, lamps, Look.GREEN))
			.thenExecute(() -> {
				for (BlockPos lamp : lamps) {
					assertLook(h, lamp.below(), Look.POST);
				}
				network.hold(line, UNKNOWN_TRAIN);
			})
			.thenWaitUntil(() -> assertLooks(h, lamps, Look.RED))
			.thenExecute(() -> network.releaseAll(UNKNOWN_TRAIN))
			.thenWaitUntil(() -> assertLooks(h, lamps, Look.GREEN))
			.thenSucceed();
	}

	private static void assertLooks(GameTestHelper h, List<BlockPos> lamps, Look look) {
		lamps.forEach(lamp -> assertLook(h, lamp, look));
	}

	private static void assertLook(GameTestHelper h, BlockPos place, Look look) {
		BlockState state = h.getLevel().getBlockState(place);
		h.assertTrue(state.is(CivBlocks.RAIL_SIGNAL) && state.getValue(RailSignalBlock.LOOK) == look,
			"signal " + look + " at " + place + " but it is " + state);
	}
}
