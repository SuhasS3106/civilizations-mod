package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.Holder;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.FakePlan;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TerritoryTest {
	@Test
	void claimGivesFreeLandToAKingdom() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> {
			int cx = Math.floorDiv(x, 16);
			int cz = Math.floorDiv(z, 16);
			if (cx >= 76 && cx < 84 && cz >= 76 && cz < 84) {
				return Land.ROCKY;
			}
			return x >= 0 && x < 1024 && z >= 0 && z < 512 ? Land.FARMLAND : Land.OTHER;
		});
		WorldPlanView plan = new FakePlan(5L, sampler);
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
		assertEquals(Realm.of(claimedBy.id), holder.realm());
	}

	@Test
	void mergedKingdomHoldsTheDistrict() {
		WorldPlanView plan = new FakePlan(9L, new FakeSampler());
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

	private static final int TEN_CHUNKS = 100;

	private static Village town(CivWorldState state, Kingdom kingdom, int chunkX, int chunkZ) {
		int id = state.villages.size() + 1;
		Village village = new Village(id, "Town " + id, new Pos(chunkX * 16 + 8, 64, chunkZ * 16 + 8), id);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
		return village;
	}

	@Test
	void aFlagTownHoldsItsLand() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "First", 0x111111);
		town(state, kingdom, 0, 0);
		Territory territory = new Territory(meadow(), state, TEN_CHUNKS);
		assertEquals(Optional.of(new District("v:1", null)), territory.at(5, 0));
		assertEquals(kingdom.id, territory.holderAt(5, 0).orElseThrow().kingdomId());
		assertEquals(Optional.empty(), territory.holderAt(20, 0));
	}

	@Test
	void aForestShowsTheKingdomAroundIt() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "First", 0x111111);
		town(state, kingdom, 72, 80);
		Territory territory = new Territory(rockAt80(), state, TEN_CHUNKS);
		District rock = territory.at(80, 80).orElseThrow();
		assertEquals(Resource.ORE, rock.resource());
		assertEquals(kingdom.id, territory.holder(rock.key()).orElseThrow().kingdomId());
	}

	@Test
	void aLostClaimDoesNotOwnItsLand() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "First", 0x111111);
		WorldPlanView plan = rockAt80();
		String rock = plan.lands().at(80, 80).orElseThrow().key();
		state.claimedLands.put(rock, kingdom.id);
		Territory territory = new Territory(plan, state, TEN_CHUNKS);
		assertEquals(kingdom.id, territory.holder(rock).orElseThrow().kingdomId());
		state.claimedLands.clear();
		assertEquals(Optional.empty(), territory.holder(rock));
	}

	@Test
	void aGapGivesTheDistrictOfATown() {
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "First", 0x111111);
		town(state, kingdom, 0, 0);
		town(state, kingdom, 29, 0);
		Territory territory = new Territory(meadow(), state, TEN_CHUNKS);
		assertEquals(Optional.of(new District("v:1", null)), territory.at(13, 0));
		assertEquals(Optional.of(new District("v:2", null)), territory.at(16, 0));
	}

	@Test
	void aDepositFollowsTheLandBelowIt() {
		WorldPlanView plan = new FakePlan(7L, new FakeSampler().land((x, z) -> Land.FOREST)
			.biome((x, z) -> "minecraft:forest"));
		Deposit deposit = IntStream.range(0, 200).boxed()
			.flatMap(x -> plan.deposits().inTile(x, 1).stream()).findFirst().orElseThrow();
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "First", 0x111111);
		Kingdom second = Kingdoms.create(state, "Second", 0x222222);
		Village town = town(state, first, deposit.chunkX(), deposit.chunkZ());
		assertEquals(first.id, new Territory(plan, state).holder(deposit.key()).orElseThrow().kingdomId());
		Kingdoms.addVillage(state, second, town);
		assertEquals(second.id, new Territory(plan, state).holder(deposit.key()).orElseThrow().kingdomId());
	}

	@Test
	void aTileIsReadyAfterTheFirstQuestion() {
		Territory territory = new Territory(meadow(), new CivWorldState(), TEN_CHUNKS);
		assertFalse(territory.isReady(TileKey.of(40, 0)));
		territory.at(40, 0);
		assertTrue(territory.isReady(TileKey.of(40, 0)));
	}

	private static WorldPlanView meadow() {
		return new FakePlan(5L, new FakeSampler().land((x, z) -> Land.OTHER));
	}

	private static WorldPlanView rockAt80() {
		return new FakePlan(5L, new FakeSampler().land((x, z) ->
			x >> 4 >= 76 && x >> 4 < 84 && z >> 4 >= 76 && z >> 4 < 84 ? Land.ROCKY : Land.OTHER));
	}

	@Test
	void neighboursOfAPlantedTownLoadWithoutAnError() {
		WorldPlanView plan = new FakePlan(9L, new FakeSampler());
		SettlementSite site = plan.sites().inCell(0, 0).get(1);
		CivWorldState state = new CivWorldState();
		Kingdom kingdom = Kingdoms.create(state, "First", 0x111111);
		Village village = new Village(1, "Oak", new Pos(site.x() + 100, site.surfaceY(), site.z()), 1L);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
		Territory territory = new Territory(plan, state);
		String planted = village.landKey().orElseThrow();

		Set<String> neighbours = territory.neighboursOf(Set.of(planted));

		assertFalse(neighbours.isEmpty());
		territory.prepareHolder(planted);
		assertEquals(kingdom.id, territory.holder(planted).orElseThrow().kingdomId());
		state.villages.clear();
		assertEquals(Optional.empty(), territory.holder(planted));
	}
}
