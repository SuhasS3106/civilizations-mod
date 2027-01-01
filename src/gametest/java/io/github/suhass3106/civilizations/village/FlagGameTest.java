package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.growth.FlagTownService;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.ChangeComplex;
import io.github.suhass3106.civilizations.network.RealmPayloads.ComplexChange;
import io.github.suhass3106.civilizations.realm.RealmRequests;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.KingOrders;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestClock;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class FlagGameTest {
	private static final int CLIFF_HEIGHT = 9;
	private static final int BODY_TICKS = 1200;

	private static void assertRefused(GameTestHelper context, FlagSiteArea area, ItemStack left, String why) {
		context.assertTrue(left.is(CivItems.FLAG) && left.getCount() == 1, "the flag stays in the hand: " + why);
		context.assertTrue(!area.flagStands(), "no flag block: " + why);
		context.assertTrue(area.planted().isEmpty(), "no settlement: " + why);
	}

	@GameTest(setupTicks = 0)
	public void aPlayerWithoutAKingdomFoundsOne(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 0);
		ItemStack left = area.use(null);
		context.assertTrue(left.isEmpty(), "the flag is used");
		context.assertTrue(area.flagStands(), "the flag block stands");
		context.assertValueEqual(area.planted().size(), 1, "settlements");
		Village village = area.planted().getFirst();
		context.assertValueEqual(village.centre, Positions.toPos(area.spot), "centre");
		context.assertValueEqual(village.citizens.size(), 5, "settlers");
		context.assertValueEqual(village.treasury.balance(), 640L, "coins of a flag without a kingdom");
		context.assertValueEqual(Kingdoms.ruledBy(area.civ.state(), area.ref()).orElseThrow().capitalId, village.id,
			"capital of the new kingdom");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aRulerSendsSettlersWithAKingsFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 1);
		Kingdom kingdom = area.home(area.ref(), 12);
		context.assertTrue(area.use(kingdom.id).isEmpty(), "the flag is used");
		Village village = area.planted().getFirst();
		context.assertTrue(kingdom.villageIds.contains(village.id), "the settlement joins the kingdom");
		context.assertValueEqual(village.treasury.balance(), 160L, "coins of a king's flag");
		context.assertValueEqual(area.settlements().stream().filter(v -> v != village).findFirst().orElseThrow()
			.citizens.size(), 7, "adults that stay at home");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void boundFlagNeedsItsRuler(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 2);
		Kingdom kingdom = area.home(new PlayerRef(new UUID(0, 4242)), 12);
		assertRefused(context, area, area.use(kingdom.id), "the flag of another ruler");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aCliffKeepsTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 3);
		for (int up = 0; up < CLIFF_HEIGHT; up++) {
			area.set(area.spot.offset(10, up, 0), Blocks.STONE);
		}
		assertRefused(context, area, area.use(null), "a cliff is near");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void waterKeepsTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 4);
		area.set(area.spot, Blocks.WATER);
		assertRefused(context, area, area.use(null), "the flag is in water");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aWallKeepsTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 5);
		BlockPos wall = area.spot.offset(1, 1, 0);
		area.set(wall.below(), Blocks.STONE);
		area.set(wall, Blocks.STONE);
		area.use(null, wall, Direction.WEST);
		context.assertTrue(area.planted().isEmpty(), "a flag on a wall starts no settlement");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theNetherKeepsTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 6);
		ServerLevel nether = area.level.getServer().getLevel(Level.NETHER);
		context.assertTrue(nether != null, "the test server has a nether");
		int villages = area.civ.state().villages.size();
		area.player.setServerLevel(nether);
		ItemStack left = area.use(null);
		area.player.setServerLevel(area.level);
		assertRefused(context, area, left, "the nether");
		context.assertValueEqual(area.civ.state().villages.size(), villages, "settlements");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void grassMakesRoomForTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 7);
		area.set(area.spot, Blocks.SHORT_GRASS);
		context.assertTrue(area.use(null, area.spot, Direction.UP).isEmpty(), "the flag is used");
		context.assertTrue(area.flagStands(), "the flag stands in the place of the grass");
		context.succeed();
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void brokenFlagReturns(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 8);
		area.use(null);
		context.assertTrue(area.flagStands(), "the flag stands");
		area.level.destroyBlock(area.spot, true);
		context.assertTrue(!area.flagStands(), "the flag is broken");
		context.assertValueEqual(area.planted().size(), 1, "the settlement stays");
		context.succeedWhen(() -> context.assertTrue(area.flagStands(), "the flag returns"));
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void theFlagDoesNotReplaceABlock(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 9);
		area.use(null);
		area.level.setBlockAndUpdate(area.spot, Blocks.CHEST.defaultBlockState());
		context.runAfterDelay(220, () -> {
			context.assertTrue(area.level.getBlockState(area.spot).is(Blocks.CHEST), "the chest stays");
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = BODY_TICKS)
	public void theSettlersAppearAtTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 10);
		area.use(null);
		context.succeedWhen(() -> context.assertValueEqual(
			area.level.getEntitiesOfClass(CitizenEntity.class, new AABB(area.spot).inflate(40)).size(), 5, "bodies"));
	}

	@GameTest(setupTicks = 0)
	public void aTownHallFitsNextToAPathAtTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 11);
		area.use(null);
		for (int along = 1; along <= 20; along++) {
			area.set(area.spot.offset(along, -1, 0), Blocks.DIRT_PATH);
		}
		Village village = area.planted().getFirst();
		BuildingDefinition hall = area.civ.definitions().get(Building.TOWN_HALL).orElseThrow();
		LevelDefinition first = hall.levels().getFirst();
		Set<Pos> network = area.civ.roads().network(area.level, village);
		context.assertTrue(SiteSearch.find(village, first, hall.buffer(), GrowthService.rotations(area.civ, first),
			network, area.civ.config().growthSiteTries(), area.civ.state().villages).isPresent(),
			"the town hall has a site that the settlement can pay");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aNewSettlementOrdersItsStreetAndTownHall(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 12);
		Kingdom kingdom = area.home(area.ref(), 12);
		area.use(kingdom.id);
		Village village = area.planted().getFirst();
		context.assertTrue(FlagTownService.runNow(area.level, village), "the town hall is ordered: " + village.chronicle);
		context.assertValueEqual(village.constructionQueue.getFirst().target.definitionId(), Building.TOWN_HALL, "job");
		context.assertTrue(!village.backlog.isEmpty(), "the settlers lay a street");
		context.assertTrue(village.backlog.stream().noneMatch(item ->
			item.pos().x() == area.spot.getX() && item.pos().z() == area.spot.getZ()), "the street goes around the flag");
		context.assertTrue(!FlagTownService.runNow(area.level, village), "one town hall is sufficient");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aSettlementGrowsAfterItsTownHall(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 13);
		area.use(null);
		Village village = area.planted().getFirst();
		FlagTownService.runNow(area.level, village);
		Simulation simulation = new Simulation(area.civ.config());
		simulation.finishJob(village, village.constructionQueue.getFirst().id);
		village.backlog.forEach(item -> area.apply(village, item));
		village.backlog.clear();
		area.civ.roads().clear();
		village.need = GrowthNeeds.need(village, area.civ.config()).orElse(null);
		context.assertTrue(village.need != null, "the settlement needs a building");
		String answer = GrowthService.runNow(area.level, village);
		context.assertTrue(village.constructionQueue.size() == 1, "the settlement orders a building: " + answer);
		context.assertTrue(area.flagStands(), "the flag stands");
		context.succeed();
	}

	@GameTest(setupTicks = 0, maxTicks = BODY_TICKS)
	public void theSettlersStartToWork(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 14);
		TestClock.dayShift(area.level.getServer());
		area.use(null);
		context.succeedWhen(() -> context.assertTrue(
			area.level.getEntitiesOfClass(CitizenEntity.class, new AABB(area.spot).inflate(40)).stream()
				.anyMatch(body -> body.task().isPresent()), "a settler has work"));
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void aKingBuildsABunkhouseAtTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 20);
		Kingdom kingdom = area.home(area.ref(), 12);
		Village town = area.settlements().getFirst();
		town.treasury.deposit(10000);
		town.stockpile.setCapacity(10000);
		town.stockpile.add(Goods.WOOD, 1000);
		area.useMilitaryFlag();
		Village complex = area.planted().getFirst();
		kingdom.rulers.clear();
		complex.backlog.forEach(item -> area.apply(complex, item));
		complex.backlog.clear();
		area.civ.roads().clear();
		KingOrders.daily(area.civ.state(), 1, area.civ.config(), area.civ.kingdomSettings());
		context.succeedWhen(() -> {
			String result = GrowthService.runNow(area.level, complex);
			context.assertTrue(!complex.constructionQueue.isEmpty(), result);
			context.assertValueEqual(complex.constructionQueue.getFirst().target.definitionId(),
				OutpostNeeds.BUNKHOUSE, "the first building");
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void aMilitaryFlagStartsAComplexAndReturns(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 15);
		area.home(area.ref(), 12);
		context.assertTrue(area.useMilitaryFlag().isEmpty(), "the flag is used");
		Village complex = area.planted().getFirst();
		context.assertValueEqual(complex.kind, VillageKind.COMPLEX, "kind");
		context.assertValueEqual(complex.buildRadius, area.civ.config().complex().radius(), "radius");
		context.assertTrue(!complex.backlog.isEmpty(), "the workers lay a street");
		context.assertTrue(area.level.getBlockState(area.spot).is(CivBlocks.MILITARY_FLAG), "the flag stands");
		area.level.destroyBlock(area.spot, true);
		context.succeedWhen(() -> context.assertTrue(
			area.level.getBlockState(area.spot).is(CivBlocks.MILITARY_FLAG), "the military flag returns"));
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void aCampInAComplexGetsAPathToTheFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 17);
		area.home(area.ref(), 12);
		Village town = area.settlements().getFirst();
		town.treasury.deposit(10_000);
		town.stockpile.setCapacity(100_000);
		town.stockpile.add(Goods.WOOD, 1_000);
		town.stockpile.add(Goods.METAL, 1_000);
		area.useMilitaryFlag();
		Village complex = area.planted().getFirst();
		BlockPos site = area.spot.offset(24, -1, 24);
		context.succeedWhen(() -> {
			if (complex.constructionQueue.isEmpty()) {
				String problem = PlacementService.confirm(area.player, "civilizations:army_camp", 1, site, 0, false).left()
					.orElse("");
				context.assertTrue(problem.isEmpty(), problem);
			}
			context.assertValueEqual(complex.constructionQueue.size(), 1, "jobs in the complex");
			context.assertTrue(town.treasury.balance() < 10_000, "the town pays");
			context.assertTrue(PlacementService.evaluate(area.player, "civilizations:house", 1, site, 0, false).right()
				.map(house -> house.village() == town).orElse(true), "a house belongs to the town");
		});
	}

	@GameTest(setupTicks = 0)
	public void onlyTheRulerRemovesAComplexAndItsFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 18);
		Kingdom kingdom = area.home(area.ref(), 12);
		area.useMilitaryFlag();
		Village complex = area.planted().getFirst();
		ChangeComplex remove = new ChangeComplex(complex.id, ComplexChange.REMOVE);

		kingdom.rulers.clear();
		kingdom.rulers.add(new PlayerRef(new UUID(0, 4243)));
		context.assertTrue(RealmRequests.changeComplex(area.player, remove).filter(ActionResult::ok).isEmpty(),
			"a different player cannot remove it");
		context.assertValueEqual(area.planted().size(), 1, "complexes after the refusal");

		kingdom.rulers.clear();
		kingdom.rulers.add(area.ref());
		context.runAfterDelay(RealmRequests.MIN_TICKS_BETWEEN_REQUESTS, () -> {
			context.assertTrue(RealmRequests.changeComplex(area.player, remove).orElseThrow().ok(),
				"the ruler removes it");
			context.assertTrue(area.planted().isEmpty(), "the complex is gone");
			context.assertTrue(area.level.getBlockState(area.spot).isAir(), "the flag block is gone");
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0)
	public void anEnlargementNeedsThreeBuildings(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 19);
		area.home(area.ref(), 12);
		area.useMilitaryFlag();
		Village complex = area.planted().getFirst();
		ActionResult result = RealmRequests.changeComplex(area.player,
			new ChangeComplex(complex.id, ComplexChange.ENLARGE)).orElseThrow();
		context.assertTrue(!result.ok(), "the enlargement is refused");
		context.assertValueEqual(result.messageKey(), "civilizations.complex.few_buildings", "message key");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aPlayerWithoutAKingdomKeepsTheMilitaryFlag(GameTestHelper context) {
		FlagSiteArea area = new FlagSiteArea(context, 16);
		context.assertValueEqual(area.useMilitaryFlag().getCount(), 1, "flags in the hand");
		context.assertTrue(area.planted().isEmpty(), "no complex");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theFlagBlockHasNoItem(GameTestHelper context) {
		context.assertTrue(CivBlocks.SETTLEMENT_FLAG.asItem() != CivItems.FLAG,
			"the pick block key does not give a flag");
		context.succeed();
	}
}
