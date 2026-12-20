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
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.Set;
import org.junit.jupiter.api.Test;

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
}
