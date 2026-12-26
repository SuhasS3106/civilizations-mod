package io.github.suhass3106.civilizations.world;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.server.level.ServerLevel;

public final class DepositTiles {
	private static final int MAX_TILES = 4096;

	private record Tile(int x, int z) {
	}

	private final Cache<Tile, List<Deposit>> tiles = CacheBuilder.newBuilder().maximumSize(MAX_TILES).build();
	private final Set<Tile> pending = ConcurrentHashMap.newKeySet();

	private Optional<Deposits> testDeposits = Optional.empty();

	public void setTestDeposits(Optional<Deposits> deposits) {
		testDeposits = deposits;
		tiles.invalidateAll();
	}

	private Optional<Deposits> deposits(ServerLevel overworld) {
		return testDeposits.or(() -> WorldPlan.of(overworld).map(WorldPlan::deposits));
	}

	public List<Deposit> in(CivServer civ, ServerLevel overworld, Area area) {
		return deposits(overworld).map(found -> in(found, area, civ.territoryExecutor())).orElse(List.of());
	}

	public boolean isReady(CivServer civ, ServerLevel overworld, Area area) {
		in(civ, overworld, area);
		return deposits(overworld).isEmpty()
			|| tilesOf(area).stream().allMatch(tile -> tiles.getIfPresent(tile) != null);
	}

	List<Deposit> in(Deposits deposits, Area area, Executor executor) {
		List<Deposit> ready = new ArrayList<>();
		for (Tile tile : tilesOf(area)) {
			List<Deposit> known = tiles.getIfPresent(tile);
			if (known == null) {
				prepare(deposits, tile, executor);
			} else {
				ready.addAll(known);
			}
		}
		return ready;
	}

	private static List<Tile> tilesOf(Area area) {
		List<Tile> found = new ArrayList<>();
		int lastX = tile(area.minChunkX() + area.size() - 1);
		int lastZ = tile(area.minChunkZ() + area.size() - 1);
		for (int x = tile(area.minChunkX()); x <= lastX; x++) {
			for (int z = tile(area.minChunkZ()); z <= lastZ; z++) {
				found.add(new Tile(x, z));
			}
		}
		return found;
	}

	private void prepare(Deposits deposits, Tile tile, Executor executor) {
		if (!pending.add(tile)) {
			return;
		}
		try {
			executor.execute(() -> {
				try {
					tiles.put(tile, deposits.inTile(tile.x(), tile.z()));
				} finally {
					pending.remove(tile);
				}
			});
		} catch (RejectedExecutionException stopped) {
			pending.remove(tile);
		}
	}

	private static int tile(int chunk) {
		return Math.floorDiv(chunk, Deposits.TILE_CHUNKS);
	}
}
