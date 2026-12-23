package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.Reach;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TerritoryService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class TerritoryChecks {
	private static final int NEW_CELL_X = 5;
	private static final int NEW_CELL_Z = 5;
	private static final long FIRST_LIMIT_MS = 500;
	private static final double CACHED_LIMIT_MS = 0.1;
	private static final int KINGDOM_SAMPLE = 10;
	private static final int MIN_MEAN_WIDTH = 1200;
	private static final int MAX_MEAN_WIDTH = 1800;
	private static final int OWN_GROUND_CELLS = 2;

	private TerritoryChecks() {
	}

	static void register() {
		WorldgenCheck.register("territoryIsFastEnough", TerritoryChecks::fastEnough);
		WorldgenCheck.register("settlementsHoldTheirOwnGround", TerritoryChecks::ownGround);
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
