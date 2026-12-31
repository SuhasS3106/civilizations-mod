package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeatsTest {
	private final CivWorldState state = new CivWorldState();
	private final Kingdom first = Kingdoms.create(state, "First", 0x111111);
	private final Kingdom second = Kingdoms.create(state, "Second", 0x222222);
	private final Village townOfTheFirstCell = town(1, VillageKind.SETTLEMENT);

	SeatsTest() {
		first.siteCell = "0:0";
		townOfTheFirstCell.siteKey = "s:0:0:0";
		town(2, VillageKind.SETTLEMENT);
		town(3, VillageKind.OUTPOST);
	}

	private Village town(int id, VillageKind kind) {
		Village village = new Village(id, "Town " + id, new Pos(id * 1000, 64, 0), id);
		village.kind = kind;
		state.villages.add(village);
		Kingdoms.addVillage(state, first, village);
		return village;
	}

	@Test
	void aPlantedTownIsASeatAndAnOutpostIsNot() {
		assertEquals(List.of("v:2"), Seats.of(state).planted().stream().map(Seat::key).toList());
	}

	@Test
	void aCapturedTownBelongsToTheWinner() {
		Kingdoms.addVillage(state, second, townOfTheFirstCell);
		assertEquals(Realm.of(second.id), Seats.of(state).realmOf(townOfTheFirstCell.siteKey));
	}

	@Test
	void aTownThatIsNotFoundedBelongsToItsCell() {
		assertEquals(Realm.ofCell("4:4"), Seats.of(new CivWorldState()).realmOf("s:4:4:1"));
		assertEquals(Realm.of(first.id), Seats.of(state).realmOf("s:0:0:3"));
	}

	@Test
	void theSameStateGivesEqualSeats() {
		assertEquals(Seats.of(state), Seats.of(state));
	}

	@Test
	void aClaimBelongsToItsKingdom() {
		state.claimedLands.put("r:0:0:0", second.id);
		assertEquals(Realm.of(second.id), Seats.of(state).claims().get("r:0:0:0"));
		assertEquals("k:" + second.id, Realm.of(second.id).key());
		assertEquals("c:4:4", Realm.ofCell("4:4").key());
	}
}
