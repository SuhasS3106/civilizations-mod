package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.LitRule;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class StructureScene {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private StructureScene() {
	}

	static boolean apply(ServerLevel level, Pos origin, ShowLayout layout, BuildingShow show) {
		boolean isLoaded = true;
		for (Map.Entry<Pos, String> fire : layout.fires().entrySet()) {
			BlockPos place = at(origin, fire.getKey());
			if (level.isLoaded(place)) {
				LitRule.wanted(layout.building(), fire.getValue(), show)
					.ifPresent(burns -> light(level, place, fire.getValue(), burns));
			} else {
				isLoaded = false;
			}
		}
		return isLoaded;
	}

	static BlockPos at(Pos origin, Pos relative) {
		return new BlockPos(origin.x() + relative.x(), origin.y() + relative.y(), origin.z() + relative.z());
	}

	private static void light(ServerLevel level, BlockPos place, String blockId, boolean burns) {
		BlockState now = level.getBlockState(place);
		if (now.hasProperty(BlockStateProperties.LIT) && now.getValue(BlockStateProperties.LIT) != burns
				&& BlockStrings.id(BlockStrings.of(now)).equals(blockId)) {
			level.setBlock(place, now.setValue(BlockStateProperties.LIT, burns), SET_FLAGS);
		}
	}
}
