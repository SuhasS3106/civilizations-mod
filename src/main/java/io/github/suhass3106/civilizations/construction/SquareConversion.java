package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.construction.TownBell.Square;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SquareConversion {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private SquareConversion() {
	}

	public static boolean convert(ServerLevel level, Village village) {
		if (!level.isLoaded(Positions.toBlockPos(village.centre))) {
			return false;
		}
		return TownBell.square(level, village)
			.filter(square -> village.constructionQueue.stream()
				.noneMatch(job -> job.target.id() == square.building().id()))
			.filter(square -> level.isLoaded(Positions.toBlockPos(square.behind())))
			.map(square -> square.hasWaystone() ? putWaystone(level, square) : putBellBack(level, square))
			.orElse(false);
	}

	private static boolean putWaystone(ServerLevel level, Square square) {
		if (!bellStandsAt(level, square, square.centre()) || !isFree(level, square.behind())) {
			return false;
		}
		int rotation = square.building().rotation();
		moveBell(level, square.centre(), square.behind());
		set(level, SquareWaystone.below(square.centre()), parsed(SquareWaystone.half(rotation, "lower")));
		set(level, square.centre(), parsed(SquareWaystone.half(rotation, "upper")));
		return true;
	}

	private static boolean putBellBack(ServerLevel level, Square square) {
		if (!bellStandsAt(level, square, square.behind()) || !isFree(level, square.centre())) {
			return false;
		}
		moveBell(level, square.behind(), square.centre());
		return true;
	}

	private static void moveBell(ServerLevel level, Pos from, Pos to) {
		BlockState bell = state(level, from);
		BlockState post = state(level, SquareWaystone.below(from));
		set(level, from, Blocks.AIR.defaultBlockState());
		set(level, SquareWaystone.below(from), Blocks.AIR.defaultBlockState());
		set(level, SquareWaystone.below(to), post);
		set(level, to, bell);
	}

	private static boolean bellStandsAt(ServerLevel level, Square square, Pos pos) {
		return TownBell.isBell(level, pos)
			&& BlockStrings.id(BlockStrings.of(state(level, SquareWaystone.below(pos))))
				.equals(BlockStrings.id(square.places().post()));
	}

	private static boolean isFree(ServerLevel level, Pos pos) {
		return List.of(pos, SquareWaystone.below(pos)).stream().allMatch(each -> state(level, each).isAir());
	}

	private static BlockState parsed(String block) {
		return BlockStrings.parse(block).orElseThrow(() -> new IllegalStateException("unknown block " + block));
	}

	private static BlockState state(ServerLevel level, Pos pos) {
		return level.getBlockState(Positions.toBlockPos(pos));
	}

	private static void set(ServerLevel level, Pos pos, BlockState state) {
		BlockPos place = Positions.toBlockPos(pos);
		level.setBlock(place, state, SET_FLAGS);
	}
}
