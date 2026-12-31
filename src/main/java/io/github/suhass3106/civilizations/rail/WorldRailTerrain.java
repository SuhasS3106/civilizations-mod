package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.build.RailTerrain;
import io.github.suhass3106.civilizations.world.LoadedLand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.Fluids;

public final class WorldRailTerrain implements RailTerrain {
	public static final TagKey<Block> RAIL_REMOVABLE =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "rail_removable"));
	private static final String AIR = "minecraft:air";

	private final ServerLevel level;
	private final WorldTerrain surface;
	private final NoiseTerrainProbe noise;

	public WorldRailTerrain(ServerLevel level) {
		this.level = level;
		this.surface = new WorldTerrain(level);
		this.noise = new NoiseTerrainProbe(level);
	}

	@Override
	public String blockAt(Pos pos) {
		if (!LoadedLand.isLoaded(level, pos.x(), pos.z())) {
			return AIR;
		}
		return BlockStrings.of(level.getBlockState(new BlockPos(pos.x(), pos.y(), pos.z())));
	}

	@Override
	public int groundY(int x, int z) {
		if (!LoadedLand.isLoaded(level, x, z)) {
			return noise.groundY(x, z);
		}
		return surface.surfaceY(x, z) + 1;
	}

	@Override
	public boolean removable(Pos pos, String block) {
		BlockState state = BlockStrings.parse(block).orElse(null);
		if (state == null) {
			return false;
		}
		BlockPos at = new BlockPos(pos.x(), pos.y(), pos.z());
		if (inside(at, BuiltinStructures.STRONGHOLD) || inside(at, BuiltinStructures.ANCIENT_CITY)) {
			return false;
		}
		if (state.is(RAIL_REMOVABLE)) {
			return true;
		}
		boolean mineshaftWood = state.is(BlockTags.PLANKS) || state.is(BlockTags.FENCES) || state.is(BlockTags.RAILS);
		return mineshaftWood
			&& (inside(at, BuiltinStructures.MINESHAFT) || inside(at, BuiltinStructures.MINESHAFT_MESA));
	}

	private boolean inside(BlockPos pos, ResourceKey<Structure> structure) {
		if (!LoadedLand.isLoaded(level, pos.getX(), pos.getZ())) {
			return false;
		}
		return level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(structure)).isValid();
	}

	@Override
	public boolean fluid(String block) {
		return BlockStrings.parse(block).map(s -> !s.getFluidState().isEmpty()).orElse(false);
	}

	@Override
	public boolean gravity(String block) {
		return BlockStrings.parse(block).map(s -> s.getBlock() instanceof FallingBlock).orElse(false);
	}

	@Override
	public boolean water(int x, int z) {
		if (!LoadedLand.isLoaded(level, x, z)) {
			return false;
		}
		BlockState top = level.getBlockState(new BlockPos(x, groundY(x, z), z));
		return top.getFluidState().is(Fluids.WATER) || top.getFluidState().is(Fluids.FLOWING_WATER);
	}
}
