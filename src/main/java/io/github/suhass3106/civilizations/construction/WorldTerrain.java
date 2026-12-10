package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class WorldTerrain implements TerrainView {
	public static final TagKey<Block> CLEARABLE = tag("clearable");
	public static final TagKey<Block> ATTACHMENT = tag("attachment");
	public static final TagKey<Block> NATURAL_GROUND = tag("natural_ground");

	private final ServerLevel level;

	public WorldTerrain(ServerLevel level) {
		this.level = level;
	}

	private static TagKey<Block> tag(String name) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	@Override
	public String blockAt(Pos pos) {
		return BlockStrings.of(level.getBlockState(new BlockPos(pos.x(), pos.y(), pos.z())));
	}

	@Override
	public int surfaceY(int x, int z) {
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
		while (y > level.getMinY() && !isGround(level.getBlockState(new BlockPos(x, y, z)))) {
			y--;
		}
		return y;
	}

	@Override
	public boolean isLoose(String block) {
		return BlockStrings.parse(block).map(state -> state.is(CLEARABLE)).orElse(false);
	}

	@Override
	public boolean isAttachment(String block) {
		return BlockStrings.parse(block).map(state -> state.is(ATTACHMENT)).orElse(false);
	}

	private static boolean isGround(BlockState state) {
		return !state.isAir() && state.getFluidState().isEmpty() && state.blocksMotion() && !state.is(CLEARABLE);
	}
}
