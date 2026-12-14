package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;

public final class WorldRoads {
	public static final int SCAN_MARGIN = 8;
	public static final int SEED_RADIUS = 3;
	public static final long LIFETIME_TICKS = 20;

	private record Cached(long gameTime, Set<Pos> reserved, Set<Pos> network) {
	}

	private final Set<String> pathBlocks;
	private final Map<Integer, Cached> cache = new ConcurrentHashMap<>();

	public WorldRoads(Set<String> pathBlocks) {
		this.pathBlocks = Set.copyOf(pathBlocks);
	}

	public Set<Pos> network(ServerLevel level, Village village) {
		long now = level.getGameTime();
		Set<Pos> reserved = reservedColumns(level);
		Cached cached = cache.get(village.id);
		if (cached != null && now - cached.gameTime() < LIFETIME_TICKS && cached.reserved().equals(reserved)) {
			return cached.network();
		}
		Set<Pos> network = RoadNetwork.connected(village.centre, scan(level, village, reserved), SEED_RADIUS);
		cache.put(village.id, new Cached(now, reserved, network));
		return network;
	}

	public void clear() {
		cache.clear();
	}

	private static Set<Pos> reservedColumns(ServerLevel level) {
		Set<Pos> reserved = new HashSet<>();
		CivServer.find(level.getServer())
			.ifPresent(civ -> civ.state().rail.reservedByNode.values().forEach(reserved::addAll));
		return Set.copyOf(reserved);
	}

	private Set<Pos> scan(ServerLevel level, Village village, Set<Pos> reserved) {
		WorldTerrain terrain = new WorldTerrain(level);
		int radius = village.buildRadius + SCAN_MARGIN;
		Set<Pos> paths = new HashSet<>();
		for (int x = village.centre.x() - radius; x <= village.centre.x() + radius; x++) {
			for (int z = village.centre.z() - radius; z <= village.centre.z() + radius; z++) {
				if (reserved.contains(new Pos(x, 0, z)) || level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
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
