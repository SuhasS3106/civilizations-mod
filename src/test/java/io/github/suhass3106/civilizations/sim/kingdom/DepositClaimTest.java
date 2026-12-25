package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DepositClaimTest {
	private record Forest() implements WorldSampler {
		@Override
		public Land land(int x, int z) {
			return Land.FOREST;
		}

		@Override
		public String biome(int x, int z) {
			return "minecraft:forest";
		}

		@Override
		public int naturalY(int x, int z) {
			return 70;
		}

		@Override
		public int roughY(int x, int z) {
			return 70;
		}

		@Override
		public int seaLevel() {
			return 63;
		}
	}

	private record Plan(SettlementSites sites, ResourceLands lands, Deposits deposits, FirstOwners firstOwners,
			WorldSampler sampler) implements WorldPlanView {
		static Plan ofForest() {
			WorldSampler sampler = new Forest();
			SettlementSites sites = new SettlementSites(7L, sampler);
			ResourceLands lands = new ResourceLands(7L, sampler, sites);
			return new Plan(sites, lands, new Deposits(7L, sampler, sites),
				new FirstOwners(7L, sites, lands, false, KingdomSettings.defaults()), sampler);
		}
	}

	private final ClaimScene scene = new ClaimScene();
	private final Plan plan = Plan.ofForest();
	private final Territory territory = new Territory(plan, scene.state);
	private final Deposit coal = coal();
	private final District forest = territory.at(coal.chunkX(), coal.chunkZ()).orElseThrow();

	private Deposit coal() {
		for (int x = 0; x < 200; x++) {
			for (Deposit deposit : plan.deposits().inTile(x, 1)) {
				boolean inForest = territory.at(deposit.chunkX(), deposit.chunkZ())
					.filter(land -> land.resource() == Resource.WOOD && territory.holder(land.key()).isEmpty()).isPresent();
				if (deposit.kind() == Kind.COAL && inForest) {
					return deposit;
				}
			}
		}
		throw new AssertionError("no coal in a free forest");
	}

	private Village claim(District district) {
		scene.district = district;
		scene.holder = territory.holder(district.key()).orElse(null);
		return scene.claim();
	}

	private void supply() {
		scene.parent.treasury.deposit(Claims.OUTPOST_COINS);
		scene.parent.stockpile.add(Goods.WOOD, Claims.OUTPOST_WOOD);
		scene.addCitizens(Claims.OUTPOST_BUILDERS, Job.BUILDER);
	}

	@Test
	void depositInTheForeignForestOfNobodyIsFree() {
		Village outpost = claim(DepositLand.district(coal));
		assertEquals(Resource.COAL, outpost.resource);
		Claims.finish(scene.state, outpost);
		assertEquals(scene.own.id, scene.state.claimedLands.get(coal.key()));
		assertEquals(Optional.of(scene.own.id), territory.holder(coal.key()).map(Holder::kingdomId));
	}

	@Test
	void landOfAnotherKingdomIsRefused() {
		scene.state.claimedLands.put(forest.key(), scene.rival.id);
		scene.district = DepositLand.district(coal);
		scene.holder = territory.holder(coal.key()).orElseThrow();
		assertEquals(Optional.of(ClaimRefusal.HELD_BY_OTHER), scene.refusal());
	}

	@Test
	void depositInTheOwnForestIsFree() {
		scene.state.claimedLands.put(forest.key(), scene.own.id);
		scene.district = DepositLand.district(coal);
		scene.holder = territory.holder(coal.key()).orElseThrow();
		assertEquals(Optional.empty(), scene.refusal());
	}

	@Test
	void secondClaimIsRefusedAndPaysBack() {
		Village outpost = claim(DepositLand.district(coal));
		scene.state.claimedLands.put(coal.key(), scene.rival.id);
		assertEquals(0, scene.parent.treasury.balance());
		Claims.finish(scene.state, outpost);
		assertEquals(Claims.OUTPOST_COINS, scene.parent.treasury.balance());
		assertEquals(Claims.OUTPOST_WOOD, scene.parent.stockpile.count(Goods.WOOD));
		assertEquals(Optional.of(ClaimRefusal.LAND_CLAIMED), scene.refusal());
	}

	@Test
	void forestAroundTheDepositCanStillBeClaimed() {
		Claims.finish(scene.state, claim(DepositLand.district(coal)));
		supply();
		Village camp = claim(forest);
		Claims.finish(scene.state, camp);
		assertEquals(Set.of(coal.key(), forest.key()), scene.state.claimedLands.keySet());
	}

	@Test
	void neighboursOfADepositLoadWithoutAnError() {
		assertTrue(territory.neighboursOf(Set.of(coal.key())).contains(forest.key()));
		territory.prepareHolder(coal.key());
	}

	@Test
	void captureMovesTheClaim() {
		Village outpost = claim(DepositLand.district(coal));
		Claims.finish(scene.state, outpost);
		outpost.buildings.add(new Building(1, OutpostNeeds.OUTPOST, 1, outpost.centre, 0, Set.of(outpost.centre), 0, 0));
		Occupation.capture(scene.state, ResearchScene.TREE, scene.rival, scene.parent, 0);
		Claims.settle(scene.state);
		assertEquals(scene.rival.id, scene.state.claimedLands.get(coal.key()));
		assertTrue(scene.state.villages.contains(outpost));
		assertTrue(scene.rival.villageIds.contains(outpost.id));
	}

	@Test
	void savedClaimLoadsAgain() {
		Claims.finish(scene.state, claim(DepositLand.district(coal)));
		JsonElement json = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, scene.state).getOrThrow();
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(scene.state, loaded);
		assertEquals(Resource.COAL, loaded.villages.getLast().resource);
	}

	@Test
	void outpostOnCoalHasTheNameOfCoal() {
		assertEquals("Coalbrook", TownNames.of(Resource.COAL));
		assertFalse(List.of(TownNames.of(Resource.ORE), TownNames.of(Resource.OIL)).contains("Coalbrook"));
	}
}
