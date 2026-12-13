package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class GrowthGameTest {
	private static final int RADIUS = 20;
	private static final int FORCE = RADIUS + 12;

	private static final class Site {
		final GameTestHelper context;
		final ServerLevel level;
		final CivServer civ;
		final BlockPos base;
		final int floorY;
		final Village village;

		Site(GameTestHelper context, int id, long treasury, int dx) {
			this.context = context;
			this.level = context.getLevel();
			this.civ = CivServer.get(level.getServer());
			this.base = context.absolutePos(BlockPos.ZERO).offset(dx, 0, 0);
			this.floorY = base.getY() - 1;
			for (int cx = (base.getX() - FORCE) >> 4; cx <= (base.getX() + FORCE) >> 4; cx++) {
				for (int cz = (base.getZ() - FORCE) >> 4; cz <= (base.getZ() + FORCE) >> 4; cz++) {
					level.setChunkForced(cx, cz, true);
				}
			}
			for (int x = -FORCE; x <= FORCE; x++) {
				for (int z = -FORCE; z <= FORCE; z++) {
					level.setBlock(base.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
					for (int y = 0; y < 12; y++) {
						level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
					}
				}
			}
			village = new Village(id, "Growth " + id, new Pos(base.getX(), floorY + 1, base.getZ()), 1L);
			village.status = Village.Status.RULED;
			village.buildRadius = RADIUS;
			village.autoGrowth = true;
			village.treasury.deposit(treasury);
			village.buildings.add(new Building(village.newId(), Building.TOWN_HALL, 1,
				new Pos(base.getX(), floorY, base.getZ()), 0, Set.of(), false, 0, 0));
			civ.state().villages.add(village);
			civ.roads().clear();
		}

		void road(int fromDx, int toDx) {
			for (int dx = fromDx; dx <= toDx; dx++) {
				level.setBlock(base.offset(dx, -1, 0), Blocks.DIRT_PATH.defaultBlockState(), 2);
			}
			civ.roads().clear();
		}

		Set<Pos> roadBlocks(int fromDx, int toDx) {
			Set<Pos> blocks = new HashSet<>();
			for (int dx = fromDx; dx <= toDx; dx++) {
				blocks.add(new Pos(base.getX() + dx, floorY, base.getZ()));
			}
			return blocks;
		}

		void close() {
			civ.state().villages.remove(village);
			for (int cx = (base.getX() - FORCE) >> 4; cx <= (base.getX() + FORCE) >> 4; cx++) {
				for (int cz = (base.getZ() - FORCE) >> 4; cz <= (base.getZ() + FORCE) >> 4; cz++) {
					level.setChunkForced(cx, cz, false);
				}
			}
			civ.roads().clear();
		}
	}

	@GameTest(setupTicks = 0)
	public void bedShortageOrdersHouseOnRoad(GameTestHelper context) {
		Site site = new Site(context, 9301, 200, 0);
		try {
			site.road(2, 16);
			site.village.need = Need.BEDS;
			String result = GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(result, "civilizations:house planned by the village", "result");
			context.assertValueEqual(site.village.constructionQueue.size(), 1, "jobs");
			ConstructionJob job = site.village.constructionQueue.get(0);
			context.assertValueEqual(job.type, ConstructionJob.Type.BUILD, "job type");
			context.assertValueEqual(job.target.definitionId(), "civilizations:house", "definition");
			context.assertValueEqual(site.village.growthJobId, job.id, "growth job id");
			context.assertValueEqual(site.village.need, null, "need cleared");
			context.assertTrue(entranceTouchesRoad(site, job),
				"entrance touches the road");
			Set<Pos> road = site.roadBlocks(2, 16);
			context.assertTrue(job.target.footprint().stream().noneMatch(p -> road.contains(new Pos(p.x(), site.floorY, p.z()))),
				"footprint covers no road block");
			context.assertTrue(job.items().stream().noneMatch(i -> road.contains(i.pos())),
				"no work item touches a road block");
		} finally {
			site.close();
		}
		context.succeed();
	}

	private static boolean entranceTouchesRoad(Site site, ConstructionJob job) {
		Set<Pos> road = site.roadBlocks(2, 16);
		return job.target.footprint().stream().anyMatch(p -> p.neighbours4().stream()
			.anyMatch(n -> road.contains(new Pos(n.x(), site.floorY, n.z()))));
	}

	@GameTest(setupTicks = 0)
	public void reserveIsKept(GameTestHelper context) {
		Site site = new Site(context, 9302, 79, 0);
		try {
			site.road(2, 16);
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
			context.assertValueEqual(site.village.need, Need.BEDS, "need unchanged");
			context.assertValueEqual(site.village.treasury.balance(), 79L, "treasury");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void noSiteClearsNeed(GameTestHelper context) {
		Site site = new Site(context, 9303, 200, 0);
		try {
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
			context.assertValueEqual(site.village.need, null, "need cleared");
			context.assertTrue(site.village.chronicle.getLast().startsWith("no site for"), "chronicle");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void unloadedAreaWaits(GameTestHelper context) {
		Site site = new Site(context, 9304, 200, 0);
		try {
			site.road(2, 16);
			site.village.need = Need.BEDS;
			Village far = new Village(9305, "Far", new Pos(site.base.getX() + 40000, site.floorY + 1, site.base.getZ()), 1L);
			far.status = Village.Status.RULED;
			far.buildRadius = RADIUS;
			far.autoGrowth = true;
			far.treasury.deposit(200);
			far.buildings.add(new Building(far.newId(), Building.TOWN_HALL, 1, far.centre, 0, Set.of(), false, 0, 0));
			far.need = Need.BEDS;
			site.civ.state().villages.add(far);
			try {
				String result = GrowthService.runNow(site.level, far);
				context.assertValueEqual(result, "area not loaded", "result");
				context.assertValueEqual(far.constructionQueue.size(), 0, "jobs");
				context.assertValueEqual(far.need, Need.BEDS, "need unchanged");
			} finally {
				site.civ.state().villages.remove(far);
			}
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void oneJobAtATime(GameTestHelper context) {
		Site site = new Site(context, 9306, 400, 0);
		try {
			site.road(2, 16);
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 1, "first job");
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 1, "still one job");
			context.assertValueEqual(site.village.need, Need.BEDS, "need kept");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void searchIsBounded(GameTestHelper context) {
		Site site = new Site(context, 9307, 200, 0);
		try {
			site.road(2, 28);
			Set<Pos> everything = new HashSet<>();
			for (int x = -FORCE; x <= FORCE; x++) {
				for (int z = -FORCE; z <= FORCE; z++) {
					everything.add(new Pos(site.base.getX() + x, site.floorY + 1, site.base.getZ() + z));
				}
			}
			site.village.buildings.add(new Building(site.village.newId(), Building.HOUSE, 1,
				new Pos(site.base.getX(), site.floorY + 1, site.base.getZ()), 0, everything, true, 1, 0));
			site.village.need = Need.BEDS;
			long start = System.nanoTime();
			String result = GrowthService.runNow(site.level, site.village);
			context.assertTrue(System.nanoTime() - start < 2_000_000_000L, "search returns quickly");
			context.assertValueEqual(result, "no site for civilizations:house", "result");
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
		} finally {
			site.close();
		}
		context.succeed();
	}
}
