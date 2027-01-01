package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class WorldRoads {
	public static final int SCAN_MARGIN = 8;
	public static final int SEED_RADIUS = 3;
	public static final long LIFETIME_TICKS = 20;
	private static final int LARGEST_TICKET = 10;

	private record Cached(long gameTime, Set<Pos> reserved, Set<Pos> network) {
	}

	private record CachedGround(long gameTime, int orders, WorldPathGround ground) {
	}

	private final Set<String> pathBlocks;
	private final Map<Integer, Cached> cache = new ConcurrentHashMap<>();
	private final Map<Integer, CachedGround> grounds = new ConcurrentHashMap<>();

	public WorldRoads(Set<String> pathBlocks) {
		this.pathBlocks = Set.copyOf(pathBlocks);
	}

	public static boolean isScanAreaLoaded(ServerLevel level, Village village) {
		int radius = village.buildRadius + SCAN_MARGIN;
		return LoadedLand.isLoaded(level, village.centre.x() - radius, village.centre.z() - radius,
			village.centre.x() + radius, village.centre.z() + radius);
	}

	public static boolean loadScanArea(ServerLevel level, Village village) {
		if (isScanAreaLoaded(level, village)) {
			return false;
		}
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL,
			new ChunkPos(village.centre.x() >> 4, village.centre.z() >> 4),
			Math.min(LARGEST_TICKET, (village.buildRadius + SCAN_MARGIN >> 4) + 1));
		return true;
	}

	public boolean isPathBlock(String block) {
		return pathBlocks.contains(block);
	}

	public Set<Pos> network(ServerLevel level, Village village) {
		long now = level.getGameTime();
		Set<Pos> reserved = reservedColumns(level);
		Cached cached = cache.get(village.id);
		if (cached != null && now - cached.gameTime() < LIFETIME_TICKS && cached.reserved().equals(reserved)) {
			return cached.network();
		}
		Set<Pos> network = RoadNetwork.connected(village.centre, centreFootprint(village),
			scan(level, village, reserved), SEED_RADIUS);
		cache.put(village.id, new Cached(now, reserved, network));
		return network;
	}

	public WorldPathGround pathGround(ServerLevel level, CivServer civ, Village village) {
		long now = level.getGameTime();
		int orders = Objects.hash(village.nextId, village.paths.size());
		CachedGround cached = grounds.get(village.id);
		if (cached != null && now - cached.gameTime() < LIFETIME_TICKS && cached.orders() == orders) {
			return cached.ground();
		}
		WorldPathGround ground = new WorldPathGround(level, civ, village);
		grounds.put(village.id, new CachedGround(now, orders, ground));
		return ground;
	}

	public void clear() {
		cache.clear();
		grounds.clear();
	}

	private static Set<Pos> centreFootprint(Village village) {
		return village.buildings.stream()
			.map(Building::footprint)
			.filter(footprint -> footprint.stream()
				.anyMatch(p -> p.x() == village.centre.x() && p.z() == village.centre.z()))
			.findFirst()
			.orElse(Set.of());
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
				if (reserved.contains(new Pos(x, 0, z)) || !LoadedLand.isLoaded(level, x, z)) {
					continue;
				}
				Pos surface = new Pos(x, terrain.surfaceY(x, z), z);
				if (pathBlocks.contains(BlockNames.id(terrain.blockAt(surface)))) {
					paths.add(surface);
				}
			}
		}
		addRoofedPaths(level, terrain, village, reserved, paths);
		village.paths.stream()
			.filter(block -> !reserved.contains(new Pos(block.x(), 0, block.z())) && isStandingPath(level, terrain, block))
			.forEach(paths::add);
		return paths;
	}

	private boolean isStandingPath(ServerLevel level, WorldTerrain terrain, Pos pos) {
		if (!LoadedLand.isLoaded(level, pos)) {
			return false;
		}
		String block = BlockNames.id(terrain.blockAt(pos));
		return pathBlocks.contains(block) || block.equals(PathPlan.DECK_BLOCK);
	}

	private void addRoofedPaths(ServerLevel level, WorldTerrain terrain, Village village, Set<Pos> reserved,
			Set<Pos> paths) {
		Set<Pos> closed = new HashSet<>(reserved);
		village.buildings.forEach(building ->
			building.footprint().forEach(column -> closed.add(new Pos(column.x(), 0, column.z()))));
		Deque<Pos> frontier = new ArrayDeque<>(paths);
		while (!frontier.isEmpty()) {
			for (Pos next : frontier.poll().neighbours4()) {
				if (!paths.contains(next) && !closed.contains(new Pos(next.x(), 0, next.z()))
						&& next.horizontalDistance(village.centre) <= village.buildRadius + SCAN_MARGIN
						&& isOpenPath(level, terrain, next)) {
					paths.add(next);
					frontier.add(next);
				}
			}
		}
	}

	private boolean isOpenPath(ServerLevel level, WorldTerrain terrain, Pos pos) {
		return LoadedLand.isLoaded(level, pos)
			&& terrain.blockAt(pos.offset(0, 1, 0)).equals(BlockStrings.AIR)
			&& pathBlocks.contains(BlockNames.id(terrain.blockAt(pos)));
	}
}
