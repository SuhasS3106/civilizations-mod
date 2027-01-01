package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.WorldRoads;
import io.github.suhass3106.civilizations.growth.FlagTownService;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.growth.OutpostService;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

public final class StationTownGameTest {
	private static final int PLACE = 60;
	private static final int NEAR = 400;
	private static final int FAR_PARENT = 9790;
	private static final int FAR_HAMLET = 9791;
	private static final String FAR_LAND = "r:0:0:9791";
	private static final Pos FAR_PLACE = new Pos(90_000, 64, 90_000);
	private static final String HOUSE = "civilizations:house";

	private static void makeHamlet(Village outpost) {
		outpost.stage = StationTowns.Stage.HAMLET;
		outpost.growthPoints = StationTowns.HOUSE_POINTS;
	}

	private static Village camp(GameTestHelper context, ClaimSite site) {
		context.assertTrue(site.claim().filter(result -> result.ok()).isPresent(), "the claim is accepted");
		Village outpost = site.outposts().getFirst();
		site.finishFirstJob(outpost);
		Claims.settle(site.civ.state());
		for (int camp = 0; camp < 2; camp++) {
			context.assertTrue(OutpostService.runNow(site.level, outpost), "a building of the outpost is ordered");
			site.finishFirstJob(outpost);
		}
		site.parent.stockpile.add(Goods.WOOD, 200);
		return outpost;
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void aStationOrderOfTheKingUsesTheParentTown(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, PLACE + 1, Land.FOREST, NEAR);
		Village outpost = camp(context, site);
		site.parent.buildings.add(new Building(site.parent.newId(), Building.TOWN_HALL, 1, site.parent.centre,
			0, Set.of(), 0, 0));
		site.parent.treasury.deposit(10000);
		long before = site.parent.treasury.balance();
		site.kingdom.rulers.clear();
		outpost.need = Need.WANTED_BUILDING;
		outpost.wantedBuilding = Building.TRAIN_STATION;
		context.succeedWhen(() -> {
			String answer = GrowthService.runNow(site.level, outpost);
			context.assertTrue(!outpost.constructionQueue.isEmpty(), answer);
			context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(),
				Building.TRAIN_STATION, "station");
			context.assertTrue(site.parent.treasury.balance() < before, "the parent pays");
			context.assertValueEqual(outpost.buildRadius, site.civ.config().outpostStationRadius(), "radius");
		});
	}

	@GameTest(setupTicks = 0)
	public void aHamletBuildsAHouseAndThenATownHall(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, PLACE, Land.FOREST, NEAR);
		Village outpost = camp(context, site);
		long before = site.parent.treasury.balance();
		makeHamlet(outpost);
		context.assertTrue(OutpostService.runNow(site.level, outpost), "the house is ordered: " + outpost.chronicle);
		context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), HOUSE, "the order");
		context.assertValueEqual(outpost.growthPoints, 0, "points after the order");
		context.assertTrue(site.parent.treasury.balance() < before, "the parent town pays");
		site.finishFirstJob(outpost);

		for (int i = 0; i < StationTowns.TOWN_CITIZENS; i++) {
			outpost.citizens.add(new Citizen(outpost.newId(), "Settler " + i, false, false));
		}
		StationTowns.daily(site.civ.state(), outpost, 1);
		context.assertValueEqual(outpost.kind, VillageKind.SETTLEMENT, "kind");
		outpost.stockpile.add(Goods.WOOD, 200);
		context.assertTrue(FlagTownService.runNow(site.level, outpost), "the town hall is ordered: " + outpost.chronicle);
		context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), Building.TOWN_HALL,
			"the order of the town");
		context.succeed();
	}

	@GameTest(setupTicks = 0, maxTicks = 200)
	public void aHouseThatIsDueLoadsTheLandOfAFarHamlet(GameTestHelper context) {
		ServerLevel level = context.getLevel().getServer().overworld();
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = civ.state();
		Village parent = new Village(FAR_PARENT, "Far parent", FAR_PLACE.offset(900, 0, 0), 1L);
		parent.treasury.deposit(1000);
		parent.stockpile.add(Goods.WOOD, 200);
		Village hamlet = new Village(FAR_HAMLET, "Far hamlet", FAR_PLACE, 1L);
		hamlet.kind = VillageKind.OUTPOST;
		hamlet.parentId = parent.id;
		hamlet.resource = Resource.WOOD;
		hamlet.districtKey = FAR_LAND;
		hamlet.autoGrowth = true;
		for (String definition : List.of(OutpostNeeds.OUTPOST, OutpostNeeds.BUNKHOUSE, OutpostNeeds.LUMBER_CAMP)) {
			hamlet.buildings.add(new Building(hamlet.newId(), definition, 1, FAR_PLACE, 0, Set.of(), 0, 0));
		}
		Kingdom kingdom = TestKingdoms.ruled(state, parent, new PlayerRef(new UUID(0, FAR_PARENT)));
		kingdom.villageIds.add(hamlet.id);
		state.villages.add(hamlet);
		state.claimedLands.put(FAR_LAND, kingdom.id);
		TestCleanup.onFinish(context, () -> {
			state.villages.removeAll(List.of(parent, hamlet));
			state.kingdoms.remove(kingdom);
			state.claimedLands.remove(FAR_LAND);
		});
		context.assertTrue(!OutpostService.runNow(level, hamlet), "an outpost without a house to build orders nothing");
		context.assertTrue(!WorldRoads.isScanAreaLoaded(level, hamlet), "the land stays away");
		makeHamlet(hamlet);
		OutpostService.runNow(level, hamlet);
		context.succeedWhen(() -> context.assertTrue(WorldRoads.isScanAreaLoaded(level, hamlet), "the land is loaded"));
	}
}
