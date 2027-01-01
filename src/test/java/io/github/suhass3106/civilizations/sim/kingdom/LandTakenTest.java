package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.FakePlan;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.Land;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarReason;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Removal;
import org.junit.jupiter.api.Test;

class LandTakenTest {
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(0, 1));
	private static final long DAY = 12;

	private final CivWorldState state = new CivWorldState();
	private final Kingdom red = Kingdoms.create(state, "Red", 0x111111);
	private final Kingdom blue = Kingdoms.create(state, "Blue", 0x222222);

	private Village town(Kingdom kingdom, int chunkX) {
		Village village = new Village(Kingdoms.nextVillageId(state), "Town", new Pos(chunkX * 16 + 8, 64, 8), 1);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
		return village;
	}

	private Village flag(Kingdom kingdom, int chunkX, Optional<PlayerRef> planter) {
		Village village = town(kingdom, chunkX);
		state.flags.add(new FlagSite(state.flags.size() + 1, village.centre.x(), village.centre.z(), village.id,
			planter, false));
		return village;
	}

	private Territory land() {
		return new Territory(new FakePlan(5L, new FakeSampler().land((x, z) -> Land.OTHER)), state);
	}

	private List<LandTaken> settle(Territory before) {
		return LandTaken.settle(state, LandChange.of(before, Seats.of(state)), DAY, 3);
	}

	@Test
	void aFlagNearAnotherKingdomTakesItsChunks() {
		town(red, 0);
		Territory before = land();
		Village flag = flag(blue, 26, Optional.of(PLAYER));
		LandTaken taken = settle(before).getFirst();
		assertEquals(DistrictKey.planted(flag.id), taken.seatKey());
		assertTrue(taken.lostByKingdom().get(red.id) > 0);
		assertTrue(taken.chunks() > taken.lostByKingdom().get(red.id));
	}

	@Test
	void ownLandIsNotTaken() {
		town(red, 0);
		Territory before = land();
		Village flag = flag(red, 26, Optional.of(PLAYER));
		LandChange change = LandChange.of(before, Seats.of(state));
		LandTaken taken = LandTaken.settle(state, change, DAY, 3).getFirst();
		long all = change.now().values().stream().flatMap(tile -> tile.seatByChunk().values().stream())
			.filter(DistrictKey.planted(flag.id)::equals).count();
		assertEquals(Map.of(), taken.lostByKingdom());
		assertTrue(taken.chunks() > 0 && taken.chunks() < all);
	}

	@Test
	void theLoserIsAngryOnce() {
		town(red, 0);
		Territory before = land();
		flag(blue, 26, Optional.of(PLAYER));
		settle(before);
		assertEquals(-40, Relations.eventsTotal(red, blue.id));
		assertEquals(0, Relations.eventsTotal(blue, red.id));
		assertEquals(-30, red.reputation.get(PLAYER));
		assertEquals(DAY, red.lastContact.get(PLAYER));
		assertEquals(List.of(), settle(before));
		assertEquals(-40, Relations.eventsTotal(red, blue.id));
		assertEquals(-30, red.reputation.get(PLAYER));
	}

	@Test
	void aComplexOnForeignLandMustGo() {
		town(red, 0);
		town(blue, 60);
		Territory before = land();
		Village complex = flag(blue, 26, Optional.of(PLAYER));
		complex.kind = VillageKind.COMPLEX;
		settle(before);
		assertEquals(List.of(new Removal(red.id, blue.id, complex.id, DAY + 3)), state.military.records.removals);
		assertEquals(-40, Relations.eventsTotal(red, blue.id));
		assertEquals(-30, red.reputation.get(PLAYER));
		assertEquals(Optional.of(WarReason.BASE), WarReason.of(state, red, blue, 1));
		Claims.followParents(state);
		assertEquals(Optional.empty(), Complexes.remove(state, complex));
		assertEquals(List.of(), state.military.records.removals);
		assertEquals(0, Relations.eventsTotal(red, blue.id));
		assertTrue(state.flags.isEmpty());
	}

	@Test
	void aPlayerWhoLosesLandDemandsNothing() {
		town(red, 0);
		red.rulers.add(PLAYER);
		Territory before = land();
		flag(blue, 26, Optional.empty()).kind = VillageKind.COMPLEX;
		settle(before);
		assertEquals(List.of(), state.military.records.removals);
	}

	@Test
	void twoFlagsInOneChangeAreCountedApart() {
		town(red, 0);
		Territory before = land();
		flag(blue, 26, Optional.of(PLAYER));
		flag(blue, -26, Optional.of(PLAYER));
		LandChange change = LandChange.of(before, Seats.of(state));
		List<LandTaken> taken = LandTaken.settle(state, change, DAY, 3);
		assertEquals(2, taken.size());
		long blueLand = change.now().values().stream().flatMap(tile -> tile.seatByChunk().values().stream())
			.filter(seat -> Realm.of(blue.id).equals(change.after().seats().realmOf(seat))).count();
		assertEquals(blueLand, taken.stream().mapToInt(LandTaken::chunks).sum());
	}

	@Test
	void aKingWithAFlagLosesOnlyRelation() {
		town(red, 0);
		Territory before = land();
		flag(blue, 26, Optional.empty());
		settle(before);
		assertEquals(-40, Relations.eventsTotal(red, blue.id));
		assertEquals(Map.of(), red.reputation);
	}

	@Test
	void aFlagFromBeforeTheMapIsSettledWithoutAnger() {
		town(red, 0);
		flag(blue, 26, Optional.of(PLAYER));
		assertEquals(List.of(), settle(land()));
		assertTrue(state.flags.getFirst().settled());
		assertEquals(0, Relations.eventsTotal(red, blue.id));
	}

	@Test
	void aPlannedFlagTakesTheSameLandAsTheRealOne() {
		town(red, 0);
		town(blue, 60);
		Territory before = land();
		Pos place = new Pos(26 * 16 + 8, 64, 8);
		LandTaken planned = LandTaken.planned(before, Seat.planned(state, place, Optional.of(blue.id)));
		flag(blue, 26, Optional.of(PLAYER));
		assertEquals(planned, settle(before).getFirst());
	}
}
