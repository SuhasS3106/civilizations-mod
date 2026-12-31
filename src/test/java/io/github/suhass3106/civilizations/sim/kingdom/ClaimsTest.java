package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ClaimsTest {
	private static final String LAND = "forest:1:2";

	private static Village settlement(CivWorldState state, Kingdom kingdom, int id, Pos centre) {
		Village v = new Village(id, "Town " + id, centre, id);
		state.villages.add(v);
		Kingdoms.addVillage(state, kingdom, v);
		return v;
	}

	private static Village outpost(CivWorldState state, Kingdom kingdom, Village parent, int id, String key) {
		Village o = new Village(id, "Outpost " + id, new Pos(500, 64, 0), id);
		o.kind = VillageKind.OUTPOST;
		o.parentId = parent.id;
		o.districtKey = key;
		state.villages.add(o);
		Kingdoms.addVillage(state, kingdom, o);
		return o;
	}

	private static Citizen builder(int id) {
		Citizen c = new Citizen(id, "Builder " + id, false, false);
		c.job = Job.BUILDER;
		return c;
	}

	@Test
	void finishWritesTheClaim() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "Ash", 1);
		Village parent = settlement(state, kingdom, 1, new Pos(0, 64, 0));
		Village outpost = outpost(state, kingdom, parent, 2, LAND);
		Claims.finish(state, outpost);
		assertEquals(kingdom.id, state.claimedLands.get(LAND));
	}

	@Test
	void slowerOutpostIsRefunded() {
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "Ash", 1);
		Kingdom second = Kingdoms.create(state, "Birch", 2);
		state.claimedLands.put(LAND, first.id);
		Village parent = settlement(state, second, 1, new Pos(0, 64, 0));
		Village outpost = outpost(state, second, parent, 2, LAND);
		outpost.citizens.add(builder(10));
		outpost.citizens.add(builder(11));

		Claims.finish(state, outpost);

		assertEquals(first.id, state.claimedLands.get(LAND));
		assertFalse(state.villages.contains(outpost));
		assertFalse(second.villageIds.contains(outpost.id));
		assertEquals(Claims.OUTPOST_COINS, parent.treasury.balance());
		assertEquals(Claims.OUTPOST_WOOD, parent.stockpile.count(Goods.WOOD));
		assertEquals(2, parent.citizens.size());
	}

	@Test
	void lostClaimGivesBackThePriceOfTheJobsInTheQueue() {
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "Ash", 1);
		Kingdom second = Kingdoms.create(state, "Birch", 2);
		state.claimedLands.put(LAND, first.id);
		Village parent = settlement(state, second, 1, new Pos(0, 64, 0));
		Village outpost = outpost(state, second, parent, 2, LAND);
		Building camp = new Building(outpost.newId(), "civilizations:lumber_camp", 1, outpost.centre, 0, Set.of(), 0, 0);
		outpost.constructionQueue.add(new ConstructionJob(outpost.newId(), ConstructionJob.Type.BUILD, camp, Effects.NONE,
			List.of(), List.of(new CoinsCost(80), new GoodsCost(Goods.WOOD, 30))));

		Claims.finish(state, outpost);

		assertEquals(Claims.OUTPOST_COINS + 80, parent.treasury.balance());
		assertEquals(Claims.OUTPOST_WOOD + 30, parent.stockpile.count(Goods.WOOD));
	}

	@Test
	void cancelledClaimGivesTheWoodBackToAFullStockpile() {
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "Ash", 1);
		Kingdom second = Kingdoms.create(state, "Birch", 2);
		state.claimedLands.put(LAND, first.id);
		Village parent = settlement(state, second, 1, new Pos(0, 64, 0));
		parent.stockpile.add(Goods.METAL, parent.stockpile.capacity());
		Village outpost = outpost(state, second, parent, 2, LAND);

		Claims.finish(state, outpost);

		assertEquals(Claims.OUTPOST_WOOD, parent.stockpile.count(Goods.WOOD));
	}

	@Test
	void settleClaimsOnlyOutpostsWithABuilding() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "Ash", 1);
		Village parent = settlement(state, kingdom, 1, new Pos(0, 64, 0));
		Village empty = outpost(state, kingdom, parent, 2, LAND);
		Claims.settle(state);
		assertFalse(state.claimedLands.containsKey(LAND));

		empty.buildings.add(new Building(empty.newId(), "civilizations:outpost", 1, new Pos(500, 64, 0), 0, Set.of(), 0, 0));
		Claims.settle(state);
		assertEquals(kingdom.id, state.claimedLands.get(LAND));
	}

	@Test
	void payerOfAnOutpostIsItsParent() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "Ash", 1);
		Village parent = settlement(state, kingdom, 1, new Pos(0, 64, 0));
		Village outpost = outpost(state, kingdom, parent, 2, LAND);
		assertEquals(parent, Claims.payer(state, outpost).orElseThrow());
		assertEquals(parent, Claims.payer(state, parent).orElseThrow());
	}

	@Test
	void outpostFollowsItsParent() {
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "Ash", 1);
		Kingdom second = Kingdoms.create(state, "Birch", 2);
		Village parent = settlement(state, first, 1, new Pos(0, 64, 0));
		Village outpost = outpost(state, first, parent, 2, LAND);
		Kingdoms.addVillage(state, second, parent);
		Claims.followParents(state);
		assertEquals(second.id, Kingdoms.of(state, outpost.id).orElseThrow().id);
	}

	@Test
	void missingParentPassesToTheNearestSettlementOfTheKingdom() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "Ash", 1);
		Village near = settlement(state, kingdom, 1, new Pos(100, 64, 0));
		settlement(state, kingdom, 3, new Pos(2000, 64, 0));
		Village outpost = outpost(state, kingdom, near, 2, LAND);
		state.villages.remove(near);
		Claims.followParents(state);
		assertEquals(Integer.valueOf(3), outpost.parentId);
	}

	@Test
	void startChargesParentAndCancelDoesNotDuplicateResources() {
		WorldSampler sampler = new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				int cx = Math.floorDiv(x, 16);
				int cz = Math.floorDiv(z, 16);
				if (cx >= 76 && cx < 84 && cz >= 76 && cz < 84) {
					return Land.ROCKY;
				}
				return Land.OTHER;
			}

			@Override
			public String biome(int x, int z) {
				return "minecraft:plains";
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
		};
		SettlementSites sites = new SettlementSites(1L, sampler);
		ResourceLands lands = new ResourceLands(1L, sampler, sites);
		FirstOwners owners = new FirstOwners(1L, sites, lands, false, KingdomSettings.defaults());
		WorldPlanView plan = new WorldPlanView() {
			@Override
			public SettlementSites sites() {
				return sites;
			}

			@Override
			public ResourceLands lands() {
				return lands;
			}

			@Override
			public Deposits deposits() {
				return new Deposits(1L, sampler, sites);
			}

			@Override
			public FirstOwners firstOwners() {
				return owners;
			}

			@Override
			public WorldSampler sampler() {
				return sampler;
			}
		};
		CivWorldState state = new CivWorldState();
		Territory territory = new Territory(plan, state);
		Kingdom first = Kingdoms.create(state, "Ash", 1);
		Kingdom second = Kingdoms.create(state, "Birch", 2);
		Pos resourceCentre = new Pos(80 * 16 + 8, 64, 80 * 16 + 8);
		Village parent = settlement(state, second, 1, new Pos(80 * 16 + 100, 64, 80 * 16 + 100));
		parent.treasury.deposit(Claims.OUTPOST_COINS + 50);
		parent.stockpile.add(Goods.WOOD, Claims.OUTPOST_WOOD + 20);
		for (int i = 0; i < Claims.OUTPOST_BUILDERS; i++) {
			parent.citizens.add(builder(parent.newId()));
		}

		Territory.District district = territory.at(resourceCentre.x() >> 4, resourceCentre.z() >> 4).orElseThrow();
		Claims.ClaimResult result = Claims.start(state, district, territory.holder(district.key()), parent,
			resourceCentre, 1L);
		Claims.Started started = assertInstanceOf(Claims.Started.class, result);
		assertEquals(50, parent.treasury.balance());
		assertEquals(20, parent.stockpile.count(Goods.WOOD));

		Village outpost = state.villages.stream().filter(v -> v.id == started.villageId()).findFirst().orElseThrow();
		state.claimedLands.put(outpost.districtKey, first.id);
		Claims.finish(state, outpost);

		assertEquals(Claims.OUTPOST_COINS + 50, parent.treasury.balance());
		assertEquals(Claims.OUTPOST_WOOD + 20, parent.stockpile.count(Goods.WOOD));
	}
}
