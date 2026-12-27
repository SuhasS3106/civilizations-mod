package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.MovingPartBlock;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class MovingParts {
	private static final String ANCHOR = "civilizations:moving_part";

	private MovingParts() {
	}

	public static boolean isAnchor(String block) {
		return block.startsWith(ANCHOR);
	}

	public static int turns(Direction facing) {
		return Math.floorMod(facing.get2DDataValue() - Direction.NORTH.get2DDataValue(), 4);
	}

	public static Map<Pos, String> cutBlocks(BlockPos anchor, BlockState state) {
		int turns = turns(state.getValue(MovingPartBlock.FACING));
		Map<Pos, String> blocks = new HashMap<>();
		for (PartShape.Cell cell : PartShape.of(state.getValue(MovingPartBlock.PART)).cut()) {
			BlockStrings.parse(cell.block()).map(block -> BlockStrings.of(TemplateTransform.rotate(block, turns)))
				.ifPresent(block -> blocks.put(
					Positions.toPos(anchor.offset(TemplateTransform.rotate(cell.place(), turns))), block));
		}
		return blocks;
	}

	public static Map<Pos, String> asBuilt(Level level, Map<Pos, String> blocks) {
		Map<Pos, String> built = new HashMap<>(blocks);
		blocks.forEach((pos, block) -> {
			if (isAnchor(block)) {
				putOldBlocks(level, built, pos, block);
			}
		});
		return built;
	}

	private static void putOldBlocks(Level level, Map<Pos, String> built, Pos pos, String block) {
		BlockPos anchor = Positions.toBlockPos(pos);
		Optional<BlockState> state = BlockStrings.parse(block);
		if (state.isPresent() && !level.getBlockState(anchor).is(CivBlocks.MOVING_PART)) {
			built.remove(pos);
			built.putAll(cutBlocks(anchor, state.get()));
		}
	}
}
