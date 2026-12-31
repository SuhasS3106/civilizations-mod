package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.construction.LandRights.Land;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.placement.PathGround;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class WorldPathGround implements PathGround {
	private static final TagKey<Block> PATH_GROUND = TagKey.create(Registries.BLOCK,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "path_ground"));
	private static final int VILLAGES_WITHIN = 512;

	private final ServerLevel level;
	private final WorldTerrain terrain;
	private final LandRights land;
	private final Set<Pos> blocked = new HashSet<>();
	private final Set<Pos> ownPaths = new HashSet<>();
	private final Map<Long, Column> known = new HashMap<>();
	private Optional<Pos> withoutAPath = Optional.empty();
	private boolean missing;

	WorldPathGround(ServerLevel level, CivServer civ, Village village) {
		this.level = level;
		land = new LandRights(level, civ, village);
		terrain = new WorldTerrain(level);
		civ.state().villages.stream()
			.filter(other -> other.centre.horizontalDistance(village.centre) <= VILLAGES_WITHIN)
			.flatMap(other -> Stream.concat(other.buildings.stream(), other.constructionQueue.stream().map(job -> job.target)))
			.forEach(building -> block(building.footprint().stream()));
		civ.state().rail.reservedByNode.values().forEach(columns -> block(columns.stream()));
		block(TownWalls.columns(level, village).stream());
		village.paths.forEach(path -> ownPaths.add(column(path)));
	}

	private void block(Stream<Pos> columns) {
		columns.forEach(pos -> blocked.add(column(pos)));
	}

	private static Pos column(Pos pos) {
		return new Pos(pos.x(), 0, pos.z());
	}

	boolean missesChunks() {
		return missing;
	}

	void noPathFrom(Pos entrance) {
		withoutAPath = Optional.of(entrance);
	}

	Optional<Pos> withoutAPath() {
		return withoutAPath;
	}

	LandRights land() {
		return land;
	}

	@Override
	public Column at(int x, int z) {
		return known.computeIfAbsent(((long) x << 32) ^ (z & 0xffffffffL), ignored -> read(x, z));
	}

	private Column read(int x, int z) {
		if (!LoadedLand.isLoaded(level, x, z)) {
			missing = true;
			return Column.BLOCKED;
		}
		Pos column = new Pos(x, 0, z);
		if (blocked.contains(column) || land.at(x, z) == Land.FOREIGN) {
			return Column.BLOCKED;
		}
		int ground = terrain.surfaceY(x, z);
		BlockState surface = level.getBlockState(new BlockPos(x, ground, z));
		if (!surface.is(PATH_GROUND) && !ownPaths.contains(column)) {
			return Column.BLOCKED;
		}
		return aboveTheGround(x, z, ground);
	}

	private Column aboveTheGround(int x, int z, int ground) {
		int water = ground;
		int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		for (int y = ground + 1; y <= top; y++) {
			BlockState state = level.getBlockState(new BlockPos(x, y, z));
			if (!state.getFluidState().isEmpty()) {
				if (!state.getFluidState().is(FluidTags.WATER)) {
					return Column.BLOCKED;
				}
				water = y;
			} else if (!state.isAir() && !state.is(WorldTerrain.CLEARABLE)) {
				return Column.BLOCKED;
			}
		}
		return water == ground ? Column.land(ground) : Column.water(water, water - ground);
	}
}
