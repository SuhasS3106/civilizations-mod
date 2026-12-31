package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.RailSignalBlock;
import io.github.suhass3106.civilizations.block.RailSignalBlock.Look;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.train.Signals;
import io.github.suhass3106.civilizations.sim.rail.train.Signals.Signal;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TickSlot;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class SignalLights {
	private static final int INTERVAL_TICKS = 10;
	private static final int LONGEST_POST = 5;
	private static final int WITHOUT_UPDATES = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final Set<Block> WALL_OF_A_LINE = Set.of(Blocks.STONE_BRICKS, Blocks.SPRUCE_LOG, Blocks.GLOWSTONE,
		Blocks.STONE_BRICK_WALL, Blocks.LANTERN);

	private SignalLights() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(SignalLights::tick);
	}

	private static void tick(MinecraftServer server) {
		if (TickSlot.SIGNAL_LIGHTS.isDue(server.getTickCount(), INTERVAL_TICKS)) {
			showLoaded(server.overworld(), CivServer.get(server).state().rail);
		}
	}

	public static void showLoaded(ServerLevel level, RailNetwork network) {
		for (RailEdge line : network.edges) {
			if (line.status == EdgeStatus.ACTIVE || line.status == EdgeStatus.ABANDONED) {
				Signals.of(network, line).stream().filter(signal -> LoadedLand.isLoaded(level, signal.lamp()))
					.forEach(signal -> show(level, signal, Signals.isRed(network, signal) ? Look.RED : Look.GREEN));
			}
		}
	}

	private static void show(ServerLevel level, Signal signal, Look look) {
		BlockPos lamp = Positions.toBlockPos(signal.lamp());
		BlockState wanted = CivBlocks.RAIL_SIGNAL.defaultBlockState()
			.setValue(HorizontalDirectionalBlock.FACING, Direction.valueOf(signal.facing().name()))
			.setValue(RailSignalBlock.LOOK, look);
		BlockState now = level.getBlockState(lamp);
		if (now == wanted) {
			return;
		}
		if (now.is(CivBlocks.RAIL_SIGNAL)) {
			level.setBlock(lamp, wanted, WITHOUT_UPDATES);
		} else if (isFree(now) || WALL_OF_A_LINE.contains(now.getBlock())) {
			level.setBlock(lamp, wanted, WITHOUT_UPDATES);
			placePost(level, lamp, wanted.setValue(RailSignalBlock.LOOK, Look.POST));
		}
	}

	private static void placePost(ServerLevel level, BlockPos lamp, BlockState post) {
		for (int below = 1; below <= LONGEST_POST; below++) {
			BlockPos place = lamp.below(below);
			BlockState now = level.getBlockState(place);
			if (!isFree(now) && !now.is(Blocks.LANTERN)) {
				return;
			}
			level.setBlock(place, post, WITHOUT_UPDATES);
		}
	}

	private static boolean isFree(BlockState state) {
		return state.canBeReplaced() && state.getFluidState().isEmpty();
	}
}
