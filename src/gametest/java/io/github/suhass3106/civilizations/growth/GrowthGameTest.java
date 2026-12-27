package io.github.suhass3106.civilizations.growth;

import static io.github.suhass3106.civilizations.growth.GrowthSite.FORCE;
import static io.github.suhass3106.civilizations.growth.GrowthSite.RADIUS;

import io.github.suhass3106.civilizations.construction.DockGround;
import io.github.suhass3106.civilizations.construction.FarDocks;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class GrowthGameTest {
	private static final String DOCK = "civilizations:dock";
	private static final int LARGEST_STEP = 1500;
	private static final int WALL = 29;
	private static final int SEA_END = 48;
	private static final int BEACH = 12;
	private static final int DRY_LAND = 15_200;
	private static final int FAR_COAST = 16_000;
	private static final int FAR_BEACH = 100;
	private static final int FAR_SEA_END = 170;

	private static boolean entranceTouchesRoad(GrowthSite site, ConstructionJob job) {
		Set<Pos> road = site.roadBlocks(2, 16);
		return job.target.footprint().stream().anyMatch(p -> p.neighbours4().stream()
			.anyMatch(n -> road.contains(new Pos(n.x(), site.floorY, n.z()))));
	}

	@GameTest(setupTicks = 0)
	public void bedShortageOrdersHouseOnRoad(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 7651, 200);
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
			context.assertTrue(site.village.need == null, "need cleared");
			context.assertTrue(entranceTouchesRoad(site, job), "the building touches the road");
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

	@GameTest(setupTicks = 0)
	public void kingUpgradesTheCampToTheHighestLevelAndStops(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 9310, 5000);
		try {
			site.road(2, FORCE);
			widen(site, 3 * RADIUS);
			site.village.stockpile.setCapacity(5000);
			site.village.stockpile.add(Goods.WOOD, 2000);
			site.village.stockpile.add(Goods.METAL, 500);
			site.village.need = Need.SOLDIERS;
			String built = GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(built, "civilizations:army_camp planned by the village", "first level");
			finishTheJob(site.village);
			site.village.need = Need.SOLDIERS;
			for (int level = 2; level <= 3; level++) {
				String upgraded = GrowthService.runNow(site.level, site.village);
				context.assertValueEqual(upgraded, "civilizations:army_camp upgrade planned by the king", "level " + level);
				ConstructionJob job = site.village.constructionQueue.getLast();
				context.assertValueEqual(job.type, ConstructionJob.Type.UPGRADE, "job type");
				context.assertValueEqual(job.target.level(), level, "level");
				context.assertValueEqual(site.village.growthJobId, job.id, "growth job id");
				finishTheJob(site.village);
				site.village.need = Need.SOLDIERS;
			}
			String last = GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(last, "no higher level of civilizations:army_camp", "after the highest level");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kingUpgradesTheLibraryToTheHighestLevelOnTheSameStreet(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 9311, 50000);
		try {
			site.road(2, FORCE);
			widen(site, 3 * RADIUS);
			site.village.stockpile.setCapacity(50000);
			site.village.stockpile.add(Goods.WOOD, 20000);
			site.village.stockpile.add(Goods.METAL, 5000);
			for (int level = 1; level <= 5; level++) {
				site.village.need = Need.KNOWLEDGE;
				String result = GrowthService.runNow(site.level, site.village);
				context.assertValueEqual(result, "civilizations:library " + (level == 1 ? "planned by the village"
					: "upgrade planned by the king"), "level " + level);
				context.assertValueEqual(site.village.constructionQueue.getLast().target.level(), level, "target level");
				finishTheJob(site.village);
			}
		} finally {
			site.close();
		}
		context.succeed();
	}

	private static GrowthSite dockSite(GameTestHelper context, int id, int offsetX) {
		GrowthSite site = new GrowthSite(context, id, 5000, offsetX);
		site.road(2, FORCE);
		widen(site, 3 * RADIUS);
		site.village.stockpile.setCapacity(5000);
		site.village.stockpile.add(Goods.WOOD, 2000);
		site.village.need = Need.WANTED_BUILDING;
		site.village.wantedBuilding = DOCK;
		return site;
	}

	private static void sea(GrowthSite site, int firstX) {
		for (int x = firstX; x <= SEA_END; x++) {
			for (int z = -SEA_END; z <= -BEACH; z++) {
				for (int y = -3; y < 0; y++) {
					site.level.setBlock(site.base.offset(x, y, z), Blocks.WATER.defaultBlockState(), 2);
				}
				for (int y = 0; y < 12; y++) {
					site.level.setBlock(site.base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
			}
		}
	}

	@GameTest(setupTicks = 0)
	public void kingFindsTheCoastForADock(GameTestHelper context) {
		GrowthSite site = dockSite(context, 9312, 0);
		try {
			sea(site, -2);
			String result = GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(result, DOCK + " planned by the village", "result");
			Building dock = site.village.constructionQueue.getFirst().target;
			context.assertValueEqual(dock.origin().y(), site.floorY - 2, "height of the lowest layer");
			context.assertFalse(DockGround.isDry(site.level, site.civ.definitions().get(DOCK).orElseThrow(),
				dock.footprint(), dock.rotation()), "the dock is at the water");
		} finally {
			site.close();
		}
		context.succeed();
	}

	private static void farCoast(GrowthSite site) {
		for (int cx = (site.base.getX() - SEA_END) >> 4; cx <= (site.base.getX() + SEA_END) >> 4; cx++) {
			for (int cz = (site.base.getZ() - FAR_SEA_END) >> 4; cz <= (site.base.getZ()) >> 4; cz++) {
				ForcedChunks.force(site.level, cx, cz);
			}
		}
		for (int x = -SEA_END; x <= SEA_END; x++) {
			for (int z = -FAR_SEA_END; z < -FORCE; z++) {
				boolean sea = z <= -FAR_BEACH;
				for (int y = -4; y < 12; y++) {
					site.level.setBlock(site.base.offset(x, y, z), (y >= 0 ? Blocks.AIR
						: sea && y >= -3 ? Blocks.WATER : Blocks.STONE).defaultBlockState(), 2);
				}
			}
		}
	}

	@GameTest(setupTicks = 0)
	public void kingBuildsADockAtAFarCoastWithAnLShapedPath(GameTestHelper context) {
		GrowthSite site = dockSite(context, 29312, FAR_COAST);
		try {
			site.village.buildRadius = RADIUS;
			farCoast(site);
			String result = GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(result, DOCK + " planned by the village", "result");
			Building dock = site.village.constructionQueue.getFirst().target;
			context.assertTrue(dock.origin().horizontalDistance(site.village.centre) > RADIUS, "the dock is in the town");
			context.assertFalse(DockGround.isDry(site.level, site.civ.definitions().get(DOCK).orElseThrow(),
				dock.footprint(), dock.rotation()), "the dock is at the water");
			context.assertFalse(site.village.paths.isEmpty(), "the dock has no path");
			FarDocks.build(site.level, site.civ, site.village);
			FarDocks.assertPathInTheNetwork(context, site.level, site.civ, site.village);
		} finally {
			site.close();
		}
		context.succeed();
	}

	private static int searchInTicks(GameTestHelper context, GrowthSite site) {
		String result = GrowthService.run(site.level, site.village, false);
		context.assertValueEqual(result, "the village looks for water for " + DOCK, "result of the first tick");
		int ticks = 0;
		while (site.civ.dockSearches().isRunning(site.village)) {
			long work = site.civ.dockSearches().tick(site.level, site.civ);
			context.assertTrue(work <= DockSearches.WORK_IN_A_TICK + LARGEST_STEP, "work in one tick: " + work);
			ticks++;
		}
		return ticks;
	}

	@GameTest(setupTicks = 0)
	public void kingSearchesTheFarCoastInManyTicks(GameTestHelper context) {
		GrowthSite site = dockSite(context, 29314, FAR_COAST + 4_600);
		try {
			site.village.buildRadius = RADIUS;
			farCoast(site);
			context.assertTrue(searchInTicks(context, site) > 2, "the search is not divided");
			context.assertValueEqual(site.village.constructionQueue.getFirst().target.definitionId(), DOCK, "ordered building");
			context.assertFalse(site.village.paths.isEmpty(), "the dock has no path");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kingBehindAWallSearchesInManyTicksAndGivesUp(GameTestHelper context) {
		GrowthSite site = dockSite(context, 29315, FAR_COAST + 5_200);
		try {
			site.village.buildRadius = RADIUS;
			farCoast(site);
			for (int along = -WALL; along <= WALL; along++) {
				for (BlockPos stone : List.of(site.base.offset(along, 0, -WALL), site.base.offset(along, 0, WALL),
						site.base.offset(-WALL, 0, along), site.base.offset(WALL, 0, along))) {
					site.level.setBlock(stone, Blocks.COBBLESTONE.defaultBlockState(), 2);
				}
			}
			context.assertTrue(searchInTicks(context, site) > 2, "the search is not divided");
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
			context.assertTrue(site.village.need == null, "the king asks again at once");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kingRefusesADockOnDryLand(GameTestHelper context) {
		GrowthSite site = dockSite(context, 9313, DRY_LAND);
		try {
			String result = GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(result, "no water for " + DOCK, "result");
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
			context.assertValueEqual(site.village.treasury.balance(), 5000L, "treasury");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kingClaimsFarLandWithoutLoadingIt(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		ServerLevel level = context.getLevel().getServer().overworld();
		Pos centre = new Pos(61_000, 64, 61_000);
		Village capital = new Village(9314, "Far king", centre.offset(1000, 0, 0), 1L);
		capital.treasury.deposit(1000);
		capital.stockpile.add(Goods.WOOD, 200);
		for (int i = 0; i < Claims.OUTPOST_BUILDERS; i++) {
			Citizen builder = new Citizen(capital.newId(), "Builder " + i, false, false);
			builder.job = Job.BUILDER;
			capital.citizens.add(builder);
		}
		Kingdom kingdom = TestKingdoms.npc(civ.state(), capital);
		Territory.District land = new Territory.District("r:9314:9314:0", null);
		try {
			context.assertTrue(FarOutposts.claim(level, civ, capital, land, centre), "the far claim is accepted");
			context.assertTrue(level.getChunkSource().getChunkNow(centre.x() >> 4, centre.z() >> 4) == null,
				"the far land is not loaded");
			context.assertValueEqual(kingdom.villageIds.size(), 2, "settlements of the king");
			Village outpost = civ.state().villages.stream()
				.filter(v -> v != capital && kingdom.villageIds.contains(v.id)).findFirst().orElseThrow();
			context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), OutpostNeeds.OUTPOST,
				"first building");
			context.assertFalse(FarOutposts.claim(level, civ, capital, land, centre), "a second claim is accepted");
		} finally {
			civ.state().villages.removeIf(v -> kingdom.villageIds.contains(v.id));
			civ.state().kingdoms.remove(kingdom);
			civ.state().claimedLands.remove(land.key());
			civ.state().links.removeIf(link -> kingdom.villageIds.contains(link.fromVillageId));
		}
		context.succeed();
	}

	private static void widen(GrowthSite site, int radius) {
		site.village.buildRadius = radius;
		int force = radius + FORCE - RADIUS;
		for (int cx = (site.base.getX() - force) >> 4; cx <= (site.base.getX() + force) >> 4; cx++) {
			for (int cz = (site.base.getZ() - force) >> 4; cz <= (site.base.getZ() + force) >> 4; cz++) {
				ForcedChunks.force(site.level, cx, cz);
			}
		}
	}

	private static void finishTheJob(Village village) {
		Building finished = village.constructionQueue.getLast().target;
		village.constructionQueue.clear();
		village.growthJobId = null;
		village.buildings.removeIf(building -> building.id() == finished.id());
		village.buildings.add(finished);
	}

	@GameTest(setupTicks = 0)
	public void reserveIsKept(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 9302, 69);
		try {
			site.road(2, 16);
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
			context.assertValueEqual(site.village.need, Need.BEDS, "need unchanged");
			context.assertValueEqual(site.village.treasury.balance(), 69L, "treasury");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void growthWaitsForWood(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 9309, 500);
		try {
			site.road(2, 16);
			site.village.stockpile.remove(Goods.WOOD, 100);
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs with no wood");
			site.village.stockpile.add(Goods.WOOD, 15);
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 1, "jobs with the wood of one house");
			context.assertValueEqual(site.village.stockpile.count(Goods.WOOD), 0L, "wood is paid");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void noSiteClearsNeed(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 9303, 200);
		try {
			site.village.need = Need.BEDS;
			GrowthService.runNow(site.level, site.village);
			context.assertValueEqual(site.village.constructionQueue.size(), 0, "jobs");
			context.assertTrue(site.village.need == null, "need cleared");
			context.assertTrue(site.village.chronicle.getLast().startsWith("no site for"), "chronicle");
		} finally {
			site.close();
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void growthWaitsForGeneratedChunks(GameTestHelper context) {
		GrowthSite site = new GrowthSite(context, 9304, 200);
		try {
			Village far = new Village(9305, "Far", new Pos(site.base.getX() + 40000, site.floorY + 1, site.base.getZ()), 1L);
			far.buildRadius = RADIUS;
			far.autoGrowth = true;
			far.treasury.deposit(200);
			far.buildings.add(new Building(far.newId(), Building.TOWN_HALL, 1, far.centre, 0, Set.of(), 0, 0));
			far.need = Need.BEDS;
			site.civ.state().villages.add(far);
			try {
				String result = GrowthService.runNow(site.level, far);
				context.assertValueEqual(result, "area not loaded", "result");
				context.assertValueEqual(far.constructionQueue.size(), 0, "jobs");
				context.assertValueEqual(far.need, Need.BEDS, "need unchanged");
				context.assertTrue(site.level.getChunkSource().getChunkNow(far.centre.x() >> 4, far.centre.z() >> 4) == null,
					"the chunk is still not generated");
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
		GrowthSite site = new GrowthSite(context, 9306, 400);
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
		GrowthSite site = new GrowthSite(context, 9307, 200);
		try {
			site.road(2, 28);
			Set<Pos> everything = new HashSet<>();
			for (int x = -FORCE; x <= FORCE; x++) {
				for (int z = -FORCE; z <= FORCE; z++) {
					everything.add(new Pos(site.base.getX() + x, site.floorY + 1, site.base.getZ() + z));
				}
			}
			site.village.buildings.add(new Building(site.village.newId(), Building.HOUSE, 1,
				new Pos(site.base.getX(), site.floorY + 1, site.base.getZ()), 0, everything, 1, 0));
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
