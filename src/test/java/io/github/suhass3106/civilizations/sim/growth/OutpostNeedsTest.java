package io.github.suhass3106.civilizations.sim.growth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OutpostNeedsTest {
	private static final String LAND = "r:0:0:0";
	private final CivWorldState state = new CivWorldState();
	private final Kingdom kingdom = Kingdoms.create(state, "Ash", 1);
	private final Village outpost = new Village(2, "Outpost 2", new Pos(0, 64, 0), 2L);

	OutpostNeedsTest() {
		outpost.kind = VillageKind.OUTPOST;
		outpost.districtKey = LAND;
		outpost.resource = Resource.WOOD;
		outpost.autoGrowth = true;
		state.villages.add(outpost);
		Kingdoms.addVillage(state, kingdom, outpost);
		state.claimedLands.put(LAND, kingdom.id);
		add(OutpostNeeds.OUTPOST);
	}

	private void add(String definition) {
		outpost.buildings.add(building(definition));
	}

	private Building building(String definition) {
		return new Building(outpost.newId(), definition, 1, outpost.centre, 0, Set.of(), 0, 0);
	}

	private Optional<String> next() {
		return OutpostNeeds.next(state, outpost);
	}

	@Test
	void theBunkhouseComesFirst() {
		assertEquals(Optional.of("civilizations:bunkhouse"), next());
	}

	@Test
	void theCampFitsTheLand() {
		add(OutpostNeeds.BUNKHOUSE);
		assertEquals(Optional.of("civilizations:lumber_camp"), next());
		outpost.resource = Resource.RICH_WOOD;
		assertEquals(Optional.of("civilizations:lumber_camp"), next());
		outpost.resource = Resource.ORE;
		assertEquals(Optional.of("civilizations:mining_camp"), next());
	}

	@Test
	void aCompleteOutpostNeedsNothing() {
		add(OutpostNeeds.BUNKHOUSE);
		add(OutpostNeeds.LUMBER_CAMP);
		assertEquals(Optional.empty(), next());
	}

	@Test
	void aHamletWithSufficientPointsNeedsAHouseAfterItsCamp() {
		outpost.stage = StationTowns.Stage.HAMLET;
		outpost.growthPoints = StationTowns.HOUSE_POINTS;
		add(OutpostNeeds.BUNKHOUSE);
		assertFalse(OutpostNeeds.houseIsDue(state, outpost));
		add(OutpostNeeds.LUMBER_CAMP);
		assertTrue(OutpostNeeds.houseIsDue(state, outpost));
		outpost.growthPoints--;
		assertFalse(OutpostNeeds.houseIsDue(state, outpost));
	}

	@Test
	void anOutpostThatIsNoHamletNeedsNoHouse() {
		outpost.growthPoints = StationTowns.HOUSE_POINTS;
		add(OutpostNeeds.BUNKHOUSE);
		add(OutpostNeeds.LUMBER_CAMP);
		assertFalse(OutpostNeeds.houseIsDue(state, outpost));
	}

	@Test
	void nothingIsOrderedBeforeTheOutpostHoldsTheLand() {
		state.claimedLands.clear();
		assertEquals(Optional.empty(), next());
	}

	@Test
	void nothingIsOrderedWhileWorkIsOpen() {
		WorkItem item = new WorkItem(WorkKind.PLACE, outpost.centre, "minecraft:stone", 1);
		outpost.backlog.add(item);
		assertEquals(Optional.empty(), next());
		outpost.backlog.clear();
		outpost.constructionQueue.add(new ConstructionJob(outpost.newId(), ConstructionJob.Type.BUILD,
			building(OutpostNeeds.BUNKHOUSE), Effects.NONE, List.of(item)));
		assertEquals(Optional.empty(), next());
	}

	@Test
	void theRulerCanStopTheOrders() {
		outpost.autoGrowth = false;
		assertEquals(Optional.empty(), next());
	}

	@Test
	void aSettlementNeedsNothingHere() {
		outpost.kind = VillageKind.SETTLEMENT;
		assertEquals(Optional.empty(), next());
	}
}
