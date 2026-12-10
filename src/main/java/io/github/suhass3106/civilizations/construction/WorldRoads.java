package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;

public final class WorldRoads {
	public static final int SCAN_MARGIN = 8;
	public static final int SEED_RADIUS = 3;
	public static final long LIFETIME_TICKS = 20;

	private record Cached(long gameTime, Set<Pos> network) {
	}

	private final Set<String> pathBlocks;
	private final Map<Integer, Cached> cache = new ConcurrentHashMap<>();

	public WorldRoads(Set<String> pathBlocks) {
		this.pathBlocks = Set.copyOf(pathBlocks);
	}

	public Set<Pos> network(ServerLevel level, Village village) {
		long now = level.getGameTime();
		Cached cached = cache.get(village.id);
		if (cached != null && now - cached.gameTime() < LIFETIME_TICKS) {
			return cached.network();
		}
		Set<Pos> network = RoadNetwork.connected(village.centre, scan(level, village), SEED_RADIUS);
		cache.put(village.id, new Cached(now, network));
		return network;
	}

	public void clear() {
		cache.clear();
	}

	private Set<Pos> scan(ServerLevel level, Village village) {
		WorldTerrain terrain = new WorldTerrain(level);
		int radius = village.buildRadius + SCAN_MARGIN;
		Set<Pos> paths = new HashSet<>();
		for (int x = village.centre.x() - radius; x <= village.centre.x() + radius; x++) {
			for (int z = village.centre.z() - radius; z <= village.centre.z() + radius; z++) {
				if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
					continue;
				}
				Pos surface = new Pos(x, terrain.surfaceY(x, z), z);
				if (pathBlocks.contains(BlockStrings.id(terrain.blockAt(surface)))) {
					paths.add(surface);
				}
			}
		}
		return paths;
	}
}
