package io.github.suhass3106.civilizations.realm;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.command.ResourceLandDebug;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.growth.OutpostService;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementQuery;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementVerdict;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.ClaimLand;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class ClaimGameTest {
	private static final int NEAR = 400;
	private static final int WIDEST_LAND = 1024;

	private static void assertRefused(GameTestHelper context, ClaimSite site, Optional<ActionResult> result,
			ClaimRefusal reason) {
		context.assertTrue(result.isPresent() && !result.get().ok(), "the claim is refused");
		context.assertValueEqual(result.get().messageKey(), reason.textKey(), "reason");
		context.assertTrue(site.outposts().isEmpty(), "a refused claim makes no outpost");
	}

	private static void claimAndSupply(GameTestHelper context, int place, Land land, String camp, String good) {
		ClaimSite site = new ClaimSite(context, place, land, NEAR);
		Optional<ActionResult> result = site.claim();
		context.assertTrue(result.isPresent() && result.get().ok(), "the claim is accepted: " + result);
		context.assertValueEqual(site.parent.treasury.balance(), 1000 - Claims.OUTPOST_COINS, "coins after the claim");
		context.assertValueEqual(site.outposts().size(), 1, "outposts");
		Village outpost = site.outposts().getFirst();
		context.assertTrue(!outpost.backlog.isEmpty(), "the builders lay a track");
		context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), OutpostNeeds.OUTPOST,
			"first job");

		site.finishFirstJob(outpost);
		Claims.settle(site.civ.state());
		context.assertValueEqual(site.civ.state().claimedLands.get(site.land), site.kingdom.id, "owner of the land");
		for (String definition : List.of(OutpostNeeds.BUNKHOUSE, camp)) {
			context.assertTrue(OutpostService.runNow(site.level, outpost), definition + " is ordered");
			context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), definition,
				"next job");
			site.finishFirstJob(outpost);
		}
		context.assertTrue(!OutpostService.runNow(site.level, outpost), "a complete outpost orders nothing");

		site.addCitizens(4, Job.IDLE);
		CivWorldState later = site.civ.state().copy();
		later.villages.removeIf(v -> !site.kingdom.villageIds.contains(v.id));
		later.kingdoms.removeIf(k -> k.id != site.kingdom.id);
		new Simulation(site.civ.config()).advance(later, later.lastTick + 4 * Time.DAY);
		Village home = later.villages.stream().filter(v -> v.id == site.parent.id).findFirst().orElseThrow();
		long mostWithoutOutpost = good.equals(Goods.WOOD) ? home.stockpile.capacity() / 2 : 0;
		context.assertTrue(home.stockpile.count(good) > mostWithoutOutpost,
			"goods arrive at the parent: " + home.stockpile.counts());
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aClaimedForestSendsWoodHome(GameTestHelper context) {
		claimAndSupply(context, 0, Land.FOREST, OutpostNeeds.LUMBER_CAMP, Goods.WOOD);
	}

	@GameTest(setupTicks = 0)
	public void claimedRockyLandSendsOreHome(GameTestHelper context) {
		claimAndSupply(context, 1, Land.ROCKY, OutpostNeeds.MINING_CAMP, Goods.ORE);
	}

	@GameTest(setupTicks = 0)
	public void theRoyalScreenOffersTheLandUnderTheRuler(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 2, Land.FOREST, NEAR);
		ViewSync sync = site.civ.viewSync();
		List<ViewPart> parts = new ArrayList<>();
		sync.sender((player, payload) -> {
			if (payload instanceof RealmDelta delta) {
				parts.addAll(delta.parts());
			}
		});
		try {
			sync.open(site.player);
		} finally {
			sync.close(site.player);
			sync.sender(ServerPlayNetworking::send);
		}
		ViewPart.LandRow row = parts.stream().filter(ViewPart.ResourcesPart.class::isInstance)
			.map(ViewPart.ResourcesPart.class::cast).findFirst().orElseThrow().lands().getFirst();
		context.assertValueEqual(row.key(), site.land, "first land");
		context.assertTrue(row.claimable(), "the land can be claimed: " + row);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aRulerWhoIsNotThereIsRefused(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 3, Land.FOREST, NEAR);
		assertRefused(context, site, RealmRequests.claimLand(site.player, new ClaimLand("r:900:900:0")),
			ClaimRefusal.NOT_THERE);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void landTooFarFromTheParentIsRefused(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 4, Land.FOREST, Claims.MAX_DISTANCE + 100);
		assertRefused(context, site, site.claim(), ClaimRefusal.TOO_FAR);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aPoorParentIsRefused(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 5, Land.FOREST, NEAR);
		site.parent.treasury.withdraw(site.parent.treasury.balance());
		assertRefused(context, site, site.claim(), ClaimRefusal.CANNOT_PAY);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aParentWithoutBuildersIsRefused(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 6, Land.FOREST, NEAR);
		site.parent.citizens.removeLast();
		assertRefused(context, site, site.claim(), ClaimRefusal.NOT_ENOUGH_BUILDERS);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void landThatAKingdomClaimedIsRefused(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 7, Land.FOREST, NEAR);
		site.civ.state().claimedLands.put(site.land, site.kingdom.id + 1);
		assertRefused(context, site, site.claim(), ClaimRefusal.LAND_CLAIMED);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aCampOnFreeLandClaimsItInOneStep(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 8, Land.FOREST, NEAR);
		site.surveyForCamp();
		BlockPos aimed = site.player.blockPosition().below();
		for (int rotation = 0; rotation < 4; rotation++) {
			PlacementService.Evaluation evaluation = PlacementService.evaluate(site.player, OutpostNeeds.LUMBER_CAMP, 1,
				aimed, rotation, false).right().orElseThrow();
			context.assertValueEqual(evaluation.claimRefusal(), Optional.empty(), "refusal with rotation " + rotation);
			context.assertValueEqual(evaluation.problems(), List.of(), "problems with rotation " + rotation);
		}
		PlacementVerdict verdict = PlacementPayloadHandler.answer(site.player,
			new PlacementQuery(OutpostNeeds.LUMBER_CAMP, 1, aimed, 1)).orElseThrow();
		context.assertTrue(verdict.problems().isEmpty() && verdict.claimsLand(), "the preview announces the claim");
		context.assertTrue(site.outposts().isEmpty(), "a preview claims nothing");

		Either<String, Integer> ordered = PlacementService.confirm(site.player, OutpostNeeds.LUMBER_CAMP, 1, aimed, 1,
			false);

		context.assertTrue(ordered.right().isPresent(), "the camp is ordered: " + ordered);
		context.assertValueEqual(site.outposts().size(), 1, "outposts");
		Village outpost = site.outposts().getFirst();
		context.assertValueEqual(outpost.constructionQueue.stream().map(job -> job.target.definitionId()).toList(),
			List.of(OutpostNeeds.OUTPOST, OutpostNeeds.LUMBER_CAMP), "jobs");
		context.assertValueEqual(outpost.constructionQueue.getLast().target.origin(), Positions.toPos(aimed),
			"place of the camp");
		context.assertValueEqual(site.parent.treasury.balance(), 1000 - Claims.OUTPOST_COINS - 50, "coins");
		context.assertValueEqual(site.parent.stockpile.count(Goods.WOOD), 200 - Claims.OUTPOST_WOOD - 15, "wood");

		site.finishFirstJob(outpost);
		site.finishFirstJob(outpost);
		Claims.settle(site.civ.state());
		context.assertValueEqual(site.civ.state().claimedLands.get(site.land), site.kingdom.id, "owner of the land");
		context.assertTrue(OutpostService.runNow(site.level, outpost), "the bunkhouse is ordered");
		context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), OutpostNeeds.BUNKHOUSE,
			"next job");
		site.finishFirstJob(outpost);
		context.assertTrue(!OutpostService.runNow(site.level, outpost), "the outpost orders no second camp");
		context.succeed();
	}

	private static void assertCampRefused(GameTestHelper context, ClaimSite site, String camp, ClaimRefusal reason) {
		site.surveyForCamp();
		BlockPos aimed = site.player.blockPosition().below();
		PlacementService.Evaluation evaluation = PlacementService.evaluate(site.player, camp, 1, aimed, 0, false)
			.right().orElseThrow();
		context.assertValueEqual(evaluation.problems(), List.of(Invalid.NEEDS_OUTPOST), "problems of the camp");
		context.assertValueEqual(evaluation.claimRefusal(), Optional.of(reason), "reason");
		context.assertTrue(PlacementService.confirm(site.player, camp, 1, aimed, 0, false).left().isPresent(),
			"the order is refused");
		context.assertTrue(site.outposts().isEmpty(), "a refused camp claims nothing");
	}

	private static PlacementService.Evaluation evaluateAtThePlayer(ClaimSite site, String camp) {
		return PlacementService.evaluate(site.player, camp, 1, site.player.blockPosition().below(), 0, false)
			.right().orElseThrow();
	}

	@GameTest(setupTicks = 0)
	public void aCoalMineClaimsTheDepositAndAMiningCampTheLandBelow(GameTestHelper context) {
		ClaimSite site = ClaimSite.onCoal(context, 15, NEAR);
		site.surveyForCamp();
		site.parent.treasury.deposit(1000);
		site.parent.stockpile.add(Goods.WOOD, 200);

		PlacementService.Evaluation mine = evaluateAtThePlayer(site, OutpostNeeds.COAL_MINE);
		PlacementService.Evaluation camp = evaluateAtThePlayer(site, OutpostNeeds.MINING_CAMP);

		context.assertValueEqual(mine.claimRefusal(), Optional.empty(), "refusal of the coal mine");
		context.assertTrue(DistrictKey.isDeposit(mine.claim().orElseThrow().district().key()),
			"the coal mine claims the deposit");
		context.assertValueEqual(camp.claimRefusal(), Optional.empty(), "refusal of the mining camp");
		context.assertValueEqual(camp.claim().orElseThrow().district().key(), site.land, "land of the mining camp");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aMiningCampDoesNotClaimAForest(GameTestHelper context) {
		assertCampRefused(context, new ClaimSite(context, 11, Land.FOREST, NEAR), OutpostNeeds.MINING_CAMP,
			ClaimRefusal.WRONG_CAMP);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aCampDoesNotClaimTheLandOfAnotherKingdom(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 12, Land.FOREST, NEAR);
		site.civ.state().claimedLands.put(site.land, site.kingdom.id + 1);
		assertCampRefused(context, site, OutpostNeeds.LUMBER_CAMP, ClaimRefusal.LAND_CLAIMED);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theClaimAndTheCampArePaidTogether(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 14, Land.FOREST, NEAR);
		site.surveyForCamp();
		site.parent.treasury.withdraw(1000 - Claims.OUTPOST_COINS - 10);
		BlockPos aimed = site.player.blockPosition().below();
		PlacementService.Evaluation evaluation = PlacementService.evaluate(site.player, OutpostNeeds.LUMBER_CAMP, 1,
			aimed, 0, false).right().orElseThrow();
		context.assertValueEqual(evaluation.claimRefusal(), Optional.empty(), "refusal");
		context.assertValueEqual(evaluation.problems(), List.of(Invalid.CANNOT_AFFORD), "problems of the camp");
		PlacementService.confirm(site.player, OutpostNeeds.LUMBER_CAMP, 1, aimed, 0, false);
		context.assertTrue(site.outposts().isEmpty(), "no claim without the money for the camp");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theParentPaysForACampThatTheRulerPlaces(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 9, Land.FOREST, NEAR);
		site.claim();
		Village outpost = site.outposts().getFirst();
		site.finishFirstJob(outpost);
		Claims.settle(site.civ.state());
		BuildingDefinition camp = site.civ.definitions().get(OutpostNeeds.LUMBER_CAMP).orElseThrow();
		SiteSearch.Site place = SiteSearch.find(outpost, site.parent, camp.levels().getFirst(), camp.buffer(),
			GrowthService.rotations(site.civ, camp.levels().getFirst()), site.civ.roads().network(site.level, outpost),
			site.civ.config().growthSiteTries(), site.civ.state().villages, site.civ.state().rail).orElseThrow();
		long coins = site.parent.treasury.balance();
		long wood = site.parent.stockpile.count(Goods.WOOD);

		Either<String, Integer> ordered = PlacementService.confirm(site.player, OutpostNeeds.LUMBER_CAMP, 1,
			Positions.toBlockPos(place.origin()), place.rotation(), false);

		context.assertTrue(ordered.right().isPresent(), "the camp is ordered: " + ordered);
		context.assertValueEqual(outpost.constructionQueue.getFirst().target.definitionId(), OutpostNeeds.LUMBER_CAMP,
			"job of the outpost");
		context.assertValueEqual(site.parent.treasury.balance(), coins - 50, "coins of the parent");
		context.assertValueEqual(site.parent.stockpile.count(Goods.WOOD), wood - 15, "wood of the parent");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void theDebugViewDrawsTheEdgeOfTheLand(GameTestHelper context) {
		ClaimSite site = new ClaimSite(context, 10, Land.FOREST, NEAR);
		boolean drawn = false;
		for (int blocks = 0; blocks <= WIDEST_LAND && !drawn; blocks += 16) {
			site.player.setPos(site.position().x() + 16, site.position().y(), site.position().z());
			site.surveyAround(ResourceLandDebug.RADIUS_CHUNKS);
			drawn = !ResourceLandDebug.edgesNear(site.civ, site.level, site.player.blockPosition()).isEmpty();
		}
		context.assertTrue(drawn, "a walk across the land reaches its edge");
		context.succeed();
	}
}
