package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlagsTest {
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef OTHER = new PlayerRef(new UUID(0, 2));
	private static final Pos TOWN = new Pos(0, 64, 0);

	private static Village town(CivWorldState state, int adults) {
		Village v = new Village(Kingdoms.nextVillageId(state), "Town", TOWN, 1);
		for (int i = 0; i < adults; i++) {
			v.citizens.add(new Citizen(v.newId(), "c" + i, false, false));
		}
		state.villages.add(v);
		return v;
	}

	private static Kingdom ruledBy(CivWorldState state, Village village, PlayerRef ruler) {
		Kingdom k = Kingdoms.create(state, "K", 0);
		k.rulers.add(ruler);
		Kingdoms.addVillage(state, k, village);
		return k;
	}

	private static Flags.PlantOrder order(Pos pos, Integer flagKingdomId, Integer sourceId, int perSlot) {
		return new Flags.PlantOrder(PLAYER, flagKingdomId, pos, sourceId, perSlot, 7);
	}

	private static Flags.PlantOrder base(Pos pos) {
		return new Flags.PlantOrder(PLAYER, null, pos, null, 16, 7, VillageKind.COMPLEX, 112);
	}

	@Test
	void aMilitaryFlagStartsAComplexOfTheNearestTown() {
		CivWorldState state = new CivWorldState();
		Village far = town(state, 10);
		far.centre = new Pos(-900, 64, 0);
		Village near = town(state, 10);
		Kingdom kingdom = ruledBy(state, far, PLAYER);
		Kingdoms.addVillage(state, kingdom, near);
		FlagResult.Planted planted = assertInstanceOf(FlagResult.Planted.class,
			Flags.plant(state, base(new Pos(200, 64, 0))));
		Village complex = state.villages.getLast();
		assertEquals(planted.villageId(), complex.id);
		assertEquals(VillageKind.COMPLEX, complex.kind);
		assertEquals(near.id, complex.parentId);
		assertEquals(112, complex.buildRadius);
		assertEquals(5, complex.citizens.size());
		assertEquals(5, complex.jobTargets.get(Job.BUILDER));
		assertEquals(5, near.citizens.size());
		assertEquals(0, complex.treasury.balance());
		assertEquals(List.of(far.id, near.id, complex.id), kingdom.villageIds);
		Simulation.applyEffects(complex, SimConfig.defaults());
		assertEquals(112, complex.buildRadius);
	}

	@Test
	void aMilitaryFlagStaysOutOfTheBuildingAreaOfEachKingdom() {
		CivWorldState state = new CivWorldState();
		ruledBy(state, town(state, 20), PLAYER);
		Village foreign = town(state, 10);
		foreign.centre = new Pos(1000, 64, 0);
		foreign.buildRadius = 64;
		ruledBy(state, foreign, OTHER);
		assertEquals(new FlagResult.Refused(FlagRefusal.IN_A_BUILDING_AREA),
			Flags.plant(state, base(new Pos(1064, 64, 0))));
		assertInstanceOf(FlagResult.Planted.class, Flags.plant(state, base(new Pos(1065, 64, 0))));
	}

	@Test
	void aMilitaryFlagNeedsAKingdomWithWorkers() {
		CivWorldState state = new CivWorldState();
		assertEquals(new FlagResult.Refused(FlagRefusal.NO_KINGDOM), Flags.plant(state, base(new Pos(500, 64, 0))));
		ruledBy(state, town(state, 9), PLAYER);
		assertEquals(new FlagResult.Refused(FlagRefusal.NOT_ENOUGH_SETTLERS),
			Flags.plant(state, base(new Pos(500, 64, 0))));
	}

	@Test
	void distanceIsExact() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 10);
		ruledBy(state, town, PLAYER);
		assertInstanceOf(FlagResult.Refused.class,
			Flags.plant(state, order(new Pos(399, 64, 0), null, town.id, 16)));
		assertEquals(0, state.flags.size());
		assertInstanceOf(FlagResult.Planted.class,
			Flags.plant(state, order(new Pos(400, 64, 0), null, town.id, 16)));
	}

	@Test
	void flagDistanceIsExactToo() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 20);
		ruledBy(state, town, PLAYER);
		Flags.plant(state, order(new Pos(400, 64, 0), null, town.id, 16));
		assertInstanceOf(FlagResult.Refused.class,
			Flags.plant(state, order(new Pos(799, 64, 0), null, town.id, 16)));
		assertInstanceOf(FlagResult.Planted.class,
			Flags.plant(state, order(new Pos(800, 64, 0), null, town.id, 16)));
	}

	@Test
	void kingLosesFiveCitizens() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 10);
		ruledBy(state, town, PLAYER);
		Flags.plant(state, order(new Pos(400, 64, 0), null, town.id, 16));
		assertEquals(5, town.citizens.stream().filter(Citizen::livingAdult).count());
		assertEquals(5, state.villages.get(1).citizens.size());
	}

	@Test
	void kingNeedsTenAdults() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 9);
		ruledBy(state, town, PLAYER);
		assertInstanceOf(FlagResult.Refused.class,
			Flags.plant(state, order(new Pos(400, 64, 0), null, town.id, 16)));
	}

	@Test
	void goodsBecomeSupplies() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 10);
		ruledBy(state, town, PLAYER);
		Flags.plant(state, order(new Pos(400, 64, 0), null, town.id, 16));
		Village flag = state.villages.get(1);
		assertEquals(160, flag.treasury.balance());
		assertEquals(240, flag.food);
		assertEquals(32, flag.stockpile.count(Goods.METAL));
		assertEquals(48, flag.stockpile.count(Goods.WOOD));
		assertEquals(512, flag.stockpile.capacity());
	}

	@Test
	void kinglessPlayerGetsAKingdom() {
		CivWorldState state = new CivWorldState();
		Flags.plant(state, order(new Pos(400, 64, 0), null, null, 64));
		assertEquals(1, state.kingdoms.size());
		assertEquals(PLAYER, state.kingdoms.get(0).rulers.get(0));
		Village flag = state.villages.get(0);
		assertEquals(640, flag.treasury.balance());
		assertEquals(960, flag.food);
		assertEquals(128, flag.stockpile.count(Goods.METAL));
		assertEquals(192, flag.stockpile.count(Goods.WOOD));
		assertEquals(5, flag.citizens.size());
	}

	@Test
	void boundFlagNeedsItsRuler() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 10);
		Kingdom other = ruledBy(state, town, OTHER);
		assertInstanceOf(FlagResult.Refused.class,
			Flags.plant(state, order(new Pos(400, 64, 0), other.id, null, 16)));
	}

	@Test
	void boundFlagPlantedByItsRuler() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 10);
		Kingdom mine = ruledBy(state, town, PLAYER);
		assertInstanceOf(FlagResult.Planted.class,
			Flags.plant(state, order(new Pos(400, 64, 0), mine.id, town.id, 16)));
	}

	private static FlagRefusal refusal(CivWorldState state, Flags.PlantOrder order) {
		return assertInstanceOf(FlagResult.Refused.class, Flags.plant(state, order)).reason();
	}

	@Test
	void eachRefusalNamesItsReason() {
		CivWorldState state = new CivWorldState();
		Village town = town(state, 9);
		Kingdom mine = ruledBy(state, town, PLAYER);
		assertEquals(FlagRefusal.NOT_THE_RULER, refusal(state, order(new Pos(400, 64, 0), mine.id + 1, null, 16)));
		assertEquals(FlagRefusal.TOO_CLOSE, refusal(state, order(new Pos(399, 64, 0), null, null, 16)));
		assertEquals(FlagRefusal.NOT_ENOUGH_SETTLERS, refusal(state, order(new Pos(400, 64, 0), null, null, 16)));
	}

	@Test
	void theNearestSettlementSendsTheSettlers() {
		CivWorldState state = new CivWorldState();
		Village far = town(state, 10);
		Kingdom mine = ruledBy(state, far, PLAYER);
		Village near = town(state, 10);
		near.centre = new Pos(1000, 64, 0);
		Kingdoms.addVillage(state, mine, near);
		Flags.plant(state, order(new Pos(1500, 64, 0), mine.id, null, 16));
		assertEquals(10, far.citizens.size());
		assertEquals(5, near.citizens.size());
	}

	@Test
	void anOutpostSendsNoSettlers() {
		CivWorldState state = new CivWorldState();
		Village outpost = town(state, 10);
		outpost.kind = VillageKind.OUTPOST;
		Kingdom mine = ruledBy(state, outpost, PLAYER);
		assertEquals(FlagRefusal.NOT_ENOUGH_SETTLERS, refusal(state, order(new Pos(400, 64, 0), mine.id, null, 16)));
	}

	@Test
	void theNewSettlementCanBuildAndGrow() {
		CivWorldState state = new CivWorldState();
		Flags.plant(state, order(new Pos(400, 64, 0), null, null, 64));
		Village flag = state.villages.getFirst();
		assertEquals(SimConfig.defaults().initialBuildRadius(), flag.buildRadius);
		assertTrue(flag.autoGrowth);
		assertEquals(2, flag.jobTargets.get(Job.BUILDER));
	}

	@Test
	void aNewKingdomGetsAColourThatNobodyUses() {
		CivWorldState state = new CivWorldState();
		Kingdoms.create(state, "Old", KingdomNames.palette().getFirst());
		Flags.plant(state, order(new Pos(400, 64, 0), null, null, 64));
		Kingdom created = state.kingdoms.getLast();
		assertTrue(KingdomNames.palette().contains(created.colour));
		assertNotEquals(state.kingdoms.getFirst().colour, created.colour);
	}

	@Test
	void theFirstBuildingKeepsAllSupplies() {
		CivWorldState state = new CivWorldState();
		Flags.plant(state, order(new Pos(400, 64, 0), null, null, 64));
		Village flag = state.villages.getFirst();
		Building hall = new Building(flag.newId(), Building.TOWN_HALL, 1, flag.centre, 0, Set.of(flag.centre), 0, 0);
		ConstructionJob job = new ConstructionJob(flag.newId(), ConstructionJob.Type.BUILD, hall, Effects.NONE, List.of());
		flag.constructionQueue.add(job);
		new Simulation(SimConfig.defaults()).finishJob(flag, job.id);
		assertEquals(1, flag.buildings.size());
		assertEquals(192, flag.stockpile.count(Goods.WOOD));
		assertEquals(Flags.FIRST_CAPACITY, flag.stockpile.capacity());
	}

	@Test
	void newSettlersAdvanceNextIdAndTakenAdultsClearOldReferences() {
		CivWorldState kinglessState = new CivWorldState();
		Flags.plant(kinglessState, order(new Pos(400, 64, 0), null, null, 64));
		Village kinglessFlag = kinglessState.villages.get(0);
		Set<Integer> ids = new HashSet<>();
		kinglessFlag.citizens.forEach(c -> ids.add(c.id));
		assertTrue(ids.add(kinglessFlag.newId()));

		CivWorldState kingState = new CivWorldState();
		Village town = town(kingState, 10);
		for (Citizen c : town.citizens) {
			c.homeBuildingId = 10;
			c.workplaceId = 20;
			c.workplaceOverride = 30;
			c.railEdgeId = 40;
			c.job = Job.BUILDER;
			c.jobOverride = Job.BUILDER;
		}
		ruledBy(kingState, town, PLAYER);
		Flags.plant(kingState, order(new Pos(400, 64, 0), null, town.id, 16));
		Village kingFlag = kingState.villages.get(1);
		Set<Integer> movedIds = new HashSet<>();
		for (Citizen c : kingFlag.citizens) {
			assertTrue(movedIds.add(c.id));
			assertNull(c.homeBuildingId);
			assertNull(c.workplaceId);
			assertNull(c.workplaceOverride);
			assertNull(c.railEdgeId);
			assertNull(c.jobOverride);
			assertEquals(Job.IDLE, c.job);
		}
		assertTrue(movedIds.add(kingFlag.newId()));
	}
}
