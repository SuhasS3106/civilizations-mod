package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.LandChange;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Realm;
import io.github.suhass3106.civilizations.sim.kingdom.Seats;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.Reach;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.Reaches;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class TerritoryChecks {
	private static final int NEW_CELL_X = 5;
	private static final int NEW_CELL_Z = 5;
	private static final long FIRST_LIMIT_MS = 500;
	private static final long CHANGE_LIMIT_MS = 2_000;
	private static final double CACHED_LIMIT_MS = 0.1;
	private static final int KINGDOM_SAMPLE = 10;
	private static final int MIN_MEAN_WIDTH = 1200;
	private static final int MAX_MEAN_WIDTH = 1800;
	private static final int OWN_GROUND_CELLS = 2;
	private static final int FIRST_CHUNK = -OWN_GROUND_CELLS * SettlementSites.CELL >> 4;
	private static final int LAST_CHUNK = ((OWN_GROUND_CELLS + 1) * SettlementSites.CELL >> 4) - 1;

	private TerritoryChecks() {
	}

	static void register() {
		WorldgenCheck.register("territoryIsFastEnough", TerritoryChecks::fastEnough);
		WorldgenCheck.register("aNewSeatIsFastEnough", TerritoryChecks::newSeatFastEnough);
		WorldgenCheck.register("settlementsHoldTheirOwnGround",TerritoryChecks::ownGround);
		WorldgenCheck.register("kingdomsAreInOnePiece", TerritoryChecks::inOnePiece);
		WorldgenCheck.register("noForeignForestInAKingdom", TerritoryChecks::noForeignForest);
	}

	private static void newSeatFastEnough(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		CivWorldState state = new CivWorldState();
		Territory before = new Territory(world, state);
		SettlementSite site = world.sites().inCell(0, 0).stream().filter(SettlementSite::capital).findFirst().orElseThrow();
		TileKey.near(ChunkKey.ofBlock(site.x(), site.z()), LandMap.TILE).forEach(before::tile);
		Kingdom kingdom = Kingdoms.create(state, "Planter", 0x445566);
		Village town = new Village(1, "New town", new Pos(site.x() + Flags.MIN_DISTANCE, site.surfaceY(), site.z()), 1L);
		state.villages.add(town);
		Kingdoms.addVillage(state, kingdom, town);
		long start = System.nanoTime();
		LandChange change = LandChange.of(before, Seats.of(state));
		long time = (System.nanoTime() - start) / 1_000_000;
		context.note("new borders after a new town: " + time + " ms for " + change.now().size() + " tiles");
		if (time >= CHANGE_LIMIT_MS) {
			context.fail("new borders took " + time + " ms (limit " + CHANGE_LIMIT_MS + " ms)");
		}
	}

	private static void ownGround(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		Territory territory = new Territory(world, new CivWorldState());
		Map<String, Integer> lost = new TreeMap<>();
		int sites = 0;
		int hurt = 0;
		for (int cellX = -OWN_GROUND_CELLS; cellX <= OWN_GROUND_CELLS; cellX++) {
			for (int cellZ = -OWN_GROUND_CELLS; cellZ <= OWN_GROUND_CELLS; cellZ++) {
				for (SettlementSite site : world.sites().inCell(cellX, cellZ)) {
					int before = lost.values().stream().mapToInt(Integer::intValue).sum();
					for (ChunkKey chunk : site.pad().chunks()) {
						String district = territory.at(chunk.x(), chunk.z()).map(Territory.District::key).orElse("none");
						if (!district.equals(site.key().text())) {
							Land land = world.sampler().land((chunk.x() << 4) + 8, (chunk.z() << 4) + 8);
							lost.merge(district.charAt(0) + " on " + land, 1, Integer::sum);
						}
					}
					sites++;
					hurt += lost.values().stream().mapToInt(Integer::intValue).sum() > before ? 1 : 0;
				}
			}
		}
		context.note(hurt + " of " + sites + " settlements do not hold all their ground: " + lost);
		if (hurt > 0) {
			context.fail(hurt + " settlements have chunks of a different district");
		}
	}

	private static void inOnePiece(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		Map<ChunkKey, Holder> held = heldLand(world);
		Set<ChunkKey> joined = new HashSet<>();
		Queue<ChunkKey> open = new ArrayDeque<>();
		held.keySet().stream()
			.filter(chunk -> isAtTheEdge(chunk) || isTown(world, chunk))
			.forEach(chunk -> {
				joined.add(chunk);
				open.add(chunk);
			});
		while (!open.isEmpty()) {
			ChunkKey chunk = open.remove();
			for (ChunkKey side : chunk.sides()) {
				if (held.containsKey(side) && sameRealm(held.get(chunk), held.get(side)) && joined.add(side)) {
					open.add(side);
				}
			}
		}
		Map<String, Integer> cutOff = new TreeMap<>();
		held.forEach((chunk, holder) -> {
			if (!joined.contains(chunk)) {
				cutOff.merge(holder.realm().key(), 1, Integer::sum);
			}
		});
		context.note(shares(world, held));
		context.note("chunks that are cut off, for each realm: " + cutOff);
		if (!cutOff.isEmpty()) {
			context.fail(cutOff.size() + " realms have land that is cut off from their towns");
		}
	}

	private static void noForeignForest(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		Map<ChunkKey, Holder> held = heldLand(world);
		Set<ResourceLand> lands = areaChunks()
			.flatMap(chunk -> world.lands().at(chunk.x(), chunk.z()).stream())
			.collect(Collectors.toSet());
		Map<String, String> foreign = new TreeMap<>();
		int surrounded = 0;
		for (ResourceLand land : lands) {
			Set<ChunkKey> around = land.chunks().stream()
				.flatMap(packed -> ChunkKey.unpack(packed).sides().stream())
				.filter(side -> !land.chunks().contains(side.packed()))
				.collect(Collectors.toSet());
			Set<Realm> realms = around.stream()
				.map(held::get)
				.filter(Objects::nonNull)
				.map(Holder::realm)
				.collect(Collectors.toSet());
			if (!held.keySet().containsAll(around) || realms.size() != 1) {
				continue;
			}
			surrounded++;
			Holder owner = held.get(ChunkKey.unpack(land.firstChunk()));
			if (owner == null || !realms.contains(owner.realm())) {
				foreign.put(land.key(), owner == null ? "nobody" : owner.realm().key());
			}
		}
		context.note(surrounded + " of " + lands.size() + " resource lands are fully inside one realm");
		if (!foreign.isEmpty()) {
			context.fail("resource lands inside one realm that a different realm holds: " + foreign);
		}
	}

	private static Map<ChunkKey, Holder> heldLand(WorldPlan world) {
		Territory territory = new Territory(world, new CivWorldState());
		Map<ChunkKey, Holder> held = new HashMap<>();
		areaChunks().forEach(chunk ->
			territory.holderAt(chunk.x(), chunk.z()).ifPresent(holder -> held.put(chunk, holder)));
		return held;
	}

	private static Stream<ChunkKey> areaChunks() {
		return IntStream.rangeClosed(FIRST_CHUNK, LAST_CHUNK).boxed()
			.flatMap(x -> IntStream.rangeClosed(FIRST_CHUNK, LAST_CHUNK).mapToObj(z -> new ChunkKey(x, z)));
	}

	private static boolean isAtTheEdge(ChunkKey chunk) {
		return chunk.x() == FIRST_CHUNK || chunk.x() == LAST_CHUNK || chunk.z() == FIRST_CHUNK || chunk.z() == LAST_CHUNK;
	}

	private static boolean isTown(WorldPlan world, ChunkKey chunk) {
		return world.sites().near(chunk.centreBlockX(), chunk.centreBlockZ(), 16).stream()
			.anyMatch(site -> ChunkKey.ofBlock(site.x(), site.z()).equals(chunk));
	}

	private static boolean sameRealm(Holder first, Holder second) {
		return first.realm().equals(second.realm());
	}

	private static String shares(WorldPlan world, Map<ChunkKey, Holder> held) {
		Reaches reaches = new Reaches(world.sampler(), Reach.DEFAULT_MAX_COST);
		Set<Long> reached = new HashSet<>();
		int middle = (FIRST_CHUNK + LAST_CHUNK) / 2 * 16;
		world.sites().near(middle, middle, (LAST_CHUNK - FIRST_CHUNK) * 16)
			.forEach(site -> reached.addAll(reaches.of(ReachSite.of(site)).keySet()));
		int size = (LAST_CHUNK - FIRST_CHUNK + 1) * (LAST_CHUNK - FIRST_CHUNK + 1);
		long own = held.keySet().stream().filter(chunk -> reached.contains(chunk.packed())).count();
		return "of 100 chunks: free " + percent(size - held.size(), size) + ", in reach of a town " + percent(own, size)
			+ ", filled " + percent(held.size() - own, size);
	}

	private static long percent(long part, long all) {
		return Math.round(100.0 * part / all);
	}

	private static void fastEnough(CheckContext context) {
		ServerLevel level = context.level();
		CivServer civ = CivServer.get(level.getServer());
		WorldPlan world = WorldPlan.of(level).orElseThrow();
		int x = NEW_CELL_X * SettlementSites.CELL + SettlementSites.CELL / 2;
		int z = NEW_CELL_Z * SettlementSites.CELL + SettlementSites.CELL / 2;
		world.sites().inCell(0, 0);
		long tLand0 = System.nanoTime();
		for (int i = 0; i < 100; i++) {
			world.sampler().land(10000 + i * 16, 10000 + i * 16);
		}
		long tLand1 = System.nanoTime();
		for (int i = 0; i < 100; i++) {
			world.sampler().naturalY(10000 + i * 16, 10000 + i * 16);
		}
		long tY1 = System.nanoTime();
		context.note("100 land=" + ((tLand1 - tLand0) / 1_000_000) + " ms, 100 naturalY=" + ((tY1 - tLand1) / 1_000_000) + " ms");
		int[] cells = {4, 4, 5, 4, 4, 5};
		for (int i = 0; i < cells.length; i += 2) {
			int px = cells[i] * SettlementSites.CELL + SettlementSites.CELL / 2;
			int pz = cells[i + 1] * SettlementSites.CELL + SettlementSites.CELL / 2;
			long t0 = System.nanoTime();
			world.lands().at(px >> 4, pz >> 4);
			long t1 = System.nanoTime();
			List<SettlementSite> nearSites = world.sites().near(px, pz, 448);
			long t2 = System.nanoTime();
			for (SettlementSite site : nearSites) {
				Reach.from(ReachSite.of(site), world.sampler(), Reach.DEFAULT_MAX_COST);
			}
			long t3 = System.nanoTime();
			context.note("cold (" + cells[i] + "," + cells[i + 1] + "): lands=" + ((t1 - t0) / 1_000_000)
				+ " ms, sites=" + ((t2 - t1) / 1_000_000) + " ms (" + nearSites.size() + " near), reach="
				+ ((t3 - t2) / 1_000_000) + " ms");
		}
		BlockPos target = new BlockPos(x, 64, z);
		long startFirst = System.nanoTime();
		TerritoryService.at(level, target);
		int chunkX = target.getX() >> 4;
		int chunkZ = target.getZ() >> 4;
		CompletableFuture.runAsync(() -> {
			while (!civ.territory().isCached(chunkX, chunkZ) && !civ.planningStopped().get()) {
				java.util.concurrent.locks.LockSupport.parkNanos(200_000L);
			}
		}).join();
		long firstMs = (System.nanoTime() - startFirst) / 1_000_000;
		long startCached = System.nanoTime();
		int iterations = 1000;
		for (int i = 0; i < iterations; i++) {
			TerritoryService.at(level, target);
		}
		double cachedMs = (System.nanoTime() - startCached) / (1_000_000.0 * iterations);
		context.note("first lookup in cell (" + NEW_CELL_X + "," + NEW_CELL_Z + "): " + firstMs
			+ " ms, cached lookup: " + String.format("%.5f", cachedMs) + " ms");
		if (firstMs >= FIRST_LIMIT_MS) {
			context.fail("first lookup took " + firstMs + " ms (limit " + FIRST_LIMIT_MS + " ms)");
		}
		if (cachedMs >= CACHED_LIMIT_MS) {
			context.fail("cached lookup took " + cachedMs + " ms (limit " + CACHED_LIMIT_MS + " ms)");
		}
		List<Integer> widths = sampleWidths(world);
		double mean = widths.stream().mapToInt(Integer::intValue).average().orElse(0);
		context.note("widths of " + widths.size() + " kingdoms: " + widths + ", mean=" + Math.round(mean) + " blocks");
		if (mean < MIN_MEAN_WIDTH || mean > MAX_MEAN_WIDTH) {
			context.fail("mean kingdom width " + Math.round(mean) + " is outside "
				+ MIN_MEAN_WIDTH + ".." + MAX_MEAN_WIDTH);
		}
	}

	private static List<Integer> sampleWidths(WorldPlan world) {
		List<Integer> widths = new ArrayList<>();
		for (int cx = 0; cx < 10 && widths.size() < KINGDOM_SAMPLE; cx++) {
			for (int cz = 0; cz < 3 && widths.size() < KINGDOM_SAMPLE; cz++) {
				List<SettlementSite> sites = world.sites().inCell(cx, cz);
				if (sites.isEmpty()) {
					continue;
				}
				Set<Long> allChunks = new HashSet<>();
				for (SettlementSite site : sites) {
					allChunks.addAll(Reach.from(ReachSite.of(site), world.sampler(), Reach.DEFAULT_MAX_COST).keySet());
				}
				int minCx = Integer.MAX_VALUE;
				int maxCx = Integer.MIN_VALUE;
				int minCz = Integer.MAX_VALUE;
				int maxCz = Integer.MIN_VALUE;
				for (long packed : allChunks) {
					ChunkKey ck = ChunkKey.unpack(packed);
					minCx = Math.min(minCx, ck.x());
					maxCx = Math.max(maxCx, ck.x());
					minCz = Math.min(minCz, ck.z());
					maxCz = Math.max(maxCz, ck.z());
				}
				int widthX = (maxCx - minCx + 1) * 16;
				int widthZ = (maxCz - minCz + 1) * 16;
				widths.add((widthX + widthZ) / 2);
			}
		}
		return widths;
	}
}
