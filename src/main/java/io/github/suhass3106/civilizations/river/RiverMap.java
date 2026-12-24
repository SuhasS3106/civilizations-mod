package io.github.suhass3106.civilizations.river;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.MoreExecutors;
import io.github.suhass3106.civilizations.sim.world.RememberedLand;
import io.github.suhass3106.civilizations.sim.world.RiverDrainage;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RiverMap {
	private static final Logger LOGGER = LoggerFactory.getLogger(RiverMap.class);
	private static final int MAX_TILES = 4096;

	private final RiverDrainage drainage;
	private final RiverTile still;
	private final Executor oneAtATime = MoreExecutors.newSequentialExecutor(Util.backgroundExecutor());
	private final LoadingCache<Long, CompletableFuture<RiverTile>> tiles = CacheBuilder.newBuilder()
		.maximumSize(MAX_TILES)
		.build(CacheLoader.from(key -> CompletableFuture.supplyAsync(() -> compute(key), oneAtATime)));

	public RiverMap(WorldSampler sampler) {
		this.drainage = new RiverDrainage(new RememberedLand((cellX, cellZ) ->
			sampler.land(QuartPos.toBlock(cellX), QuartPos.toBlock(cellZ))));
		this.still = RiverTile.still(sampler.seaLevel());
	}

	public Optional<RiverTile> tile(long key) {
		return Optional.ofNullable(tiles.getUnchecked(key).getNow(null));
	}

	public CompletableFuture<RiverTile> request(long key) {
		return tiles.getUnchecked(key);
	}

	private RiverTile compute(long key) {
		try {
			RiverTile tile = new RiverTile(still.seaLevel(), drainage.tile(ChunkPos.getX(key), ChunkPos.getZ(key)));
			return tile.isStill() ? still : tile;
		} catch (RuntimeException broken) {
			LOGGER.error("The river tile {}, {} failed", ChunkPos.getX(key), ChunkPos.getZ(key), broken);
			return still;
		}
	}
}
