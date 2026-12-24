package io.github.suhass3106.civilizations.river;

import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import java.util.Optional;
import java.util.function.LongFunction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class RiverCurrent {
	private static final String OTHER_RIVER_MOD = "dynamicwaters";
	private static final boolean ACTIVE = !FabricLoader.getInstance().isModLoaded(OTHER_RIVER_MOD);

	private static volatile LongFunction<Optional<RiverTile>> clientTiles = key -> Optional.empty();

	private RiverCurrent() {
	}

	public static void useClientTiles(LongFunction<Optional<RiverTile>> tiles) {
		clientTiles = tiles;
	}

	public static Vec3 at(BlockGetter level, BlockPos pos) {
		return tile(level, RiverTile.keyAt(pos.getX(), pos.getZ()))
			.map(tile -> tile.currentAt(pos))
			.orElse(Vec3.ZERO);
	}

	public static Optional<RiverMap> map(ServerLevel level) {
		return ACTIVE ? PlannedLevel.of(level.getChunkSource().randomState()).map(PlannedLevel::rivers) : Optional.empty();
	}

	private static Optional<RiverTile> tile(BlockGetter level, long key) {
		if (level instanceof ServerLevel server) {
			return map(server).flatMap(map -> map.tile(key));
		}
		return level instanceof Level ? clientTiles.apply(key) : Optional.empty();
	}
}
