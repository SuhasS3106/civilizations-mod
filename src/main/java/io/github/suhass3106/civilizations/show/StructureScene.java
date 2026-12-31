package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.LitRule;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;

final class StructureScene {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private static final int SMOKE_PUFFS = 6;
	private static final double SMOKE_SPREAD = 0.5;
	private static final double SMOKE_SPEED = 0.02;

	private StructureScene() {
	}

	static boolean apply(ServerLevel level, Pos origin, ShowLayout layout, BuildingShow show, boolean mayAddParts) {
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
		for (Map.Entry<Pos, BlockState> anchor : layout.anchors().entrySet()) {
			BlockPos place = at(origin, anchor.getKey());
			if (level.isLoaded(place)) {
				showPart(level, place, anchor.getValue(), show, mayAddParts);
			} else {
				isLoaded = false;
			}
		}
		return isLoaded;
	}

	static void smoke(ServerLevel level, Pos origin, ShowLayout layout, BuildingShow show) {
		if (show.isStopped()) {
			Vec3 roof = Vec3.atCenterOf(at(origin, layout.roof()));
			level.sendParticles(ParticleTypes.LARGE_SMOKE, roof.x, roof.y + 1, roof.z, SMOKE_PUFFS, SMOKE_SPREAD, SMOKE_SPREAD,
				SMOKE_SPREAD, SMOKE_SPEED);
		}
	}

	private static BlockPos at(Pos origin, Pos relative) {
		return new BlockPos(origin.x() + relative.x(), origin.y() + relative.y(), origin.z() + relative.z());
	}

	private static void light(ServerLevel level, BlockPos place, String blockId, boolean burns) {
		BlockState now = level.getBlockState(place);
		BooleanProperty property = now.hasProperty(BlockStateProperties.LIT) ? BlockStateProperties.LIT
			: BlockStateProperties.OPEN;
		if (now.hasProperty(property) && now.getValue(property) != burns
				&& BlockNames.id(BlockStrings.of(now)).equals(blockId)) {
			level.setBlock(place, now.setValue(property, burns), SET_FLAGS);
		}
	}

	private static void showPart(ServerLevel level, BlockPos place, BlockState anchor, BuildingShow show,
			boolean mayAddParts) {
		if (mayAddParts && level.getBlockState(place) != anchor) {
			addToAnOldBuilding(level, place, anchor);
		}
		if (level.getBlockEntity(place) instanceof MovingPartBlockEntity part) {
			part.show(show);
		}
	}

	private static void addToAnOldBuilding(ServerLevel level, BlockPos place, BlockState anchor) {
		Map<Pos, String> old = MovingParts.cutBlocks(place, anchor);
		BlockState now = level.getBlockState(place);
		String standing = old.get(Positions.toPos(place));
		boolean isFree = now.isAir() || now.is(anchor.getBlock());
		boolean isTheOldPart = standing != null && hasSameId(now, standing);
		if (!isFree && !isTheOldPart) {
			return;
		}
		old.forEach((pos, block) -> {
			BlockPos cut = Positions.toBlockPos(pos);
			if (hasSameId(level.getBlockState(cut), block)) {
				level.setBlock(cut, Blocks.AIR.defaultBlockState(), SET_FLAGS);
			}
		});
		level.setBlock(place, anchor, SET_FLAGS);
	}

	private static boolean hasSameId(BlockState state, String block) {
		return BlockNames.id(BlockStrings.of(state)).equals(BlockNames.id(block));
	}
}
