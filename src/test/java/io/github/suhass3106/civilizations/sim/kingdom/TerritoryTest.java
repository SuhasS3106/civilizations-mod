package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TerritoryTest {
	private static WorldPlanView plan(long seed, WorldSampler sampler, boolean npcOwns) {
		SettlementSites sites = new SettlementSites(seed, sampler);
		ResourceLands lands = new ResourceLands(seed, sampler, sites);
		FirstOwners owners = new FirstOwners(seed, sites, lands, npcOwns, KingdomSettings.defaults());
		return new WorldPlanView() {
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
				return new Deposits(seed, sampler, sites);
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
	}

	@Test
	void claimReplacesTheFirstOwner() {
		WorldSampler sampler = new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				int cx = Math.floorDiv(x, 16);
				int cz = Math.floorDiv(z, 16);
				if (cx >= 76 && cx < 84 && cz >= 76 && cz < 84) {
					return Land.ROCKY;
				}
				return x >= 0 && x < 1024 && z >= 0 && z < 512 ? Land.FARMLAND : Land.OTHER;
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
		WorldPlanView plan = plan(5L, sampler, false);
		CivWorldState state = new CivWorldState();
		Kingdom claimedBy = Kingdoms.create(state, "Ironhold", 0x112233);
		claimedBy.siteCell = "1:1";
		Territory territory = new Territory(plan, state);
		District district = territory.at(80, 80).orElseThrow();
		assertEquals(Resource.ORE, district.resource());
		assertEquals(Optional.empty(), territory.holder(district.key()));
		state.claimedLands.put(district.key(), claimedBy.id);
		Holder holder = territory.holderAt(80, 80).orElseThrow();
		assertEquals(claimedBy.id, holder.kingdomId());
		assertEquals("Ironhold", holder.name());
	}

	@Test
	void mergedKingdomHoldsTheDistrict() {
		WorldSampler sampler = new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				return Land.FARMLAND;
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
		WorldPlanView plan = plan(9L, sampler, false);
		SettlementSite site = plan.sites().inCell(0, 0).get(1);
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "First", 0x111111);
		first.siteCell = "0:0";
		Kingdom second = Kingdoms.create(state, "Second", 0x222222);
		second.siteCell = "1:0";
		Village village = new Village(1, "Oak", new Pos(site.x(), site.surfaceY(), site.z()), site.seed());
		village.siteKey = site.key().text();
		state.villages.add(village);
		Kingdoms.addVillage(state, first, village);
		Territory territory = new Territory(plan, state);
		int cx = Math.floorDiv(site.x(), 16);
		int cz = Math.floorDiv(site.z(), 16);
		assertEquals(first.id, territory.holderAt(cx, cz).orElseThrow().kingdomId());
		Kingdoms.addVillage(state, second, village);
		Holder moved = territory.holderAt(cx, cz).orElseThrow();
		assertEquals(second.id, moved.kingdomId());
		assertEquals("Second", moved.name());
		assertTrue(territory.at(cx, cz).isPresent());
	}
}
