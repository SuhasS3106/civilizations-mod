package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.world.FakePlan;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.FakeSampler.LandAt;
import io.github.suhass3106.civilizations.sim.world.Land;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FlagSpotsTest {
	private static final Pos CAPITAL = new Pos(8, 64, 8);

	private final CivWorldState state = new CivWorldState();
	private final Kingdom red = Kingdoms.create(state, "Red", 0x111111);
	private final Kingdom blue = Kingdoms.create(state, "Blue", 0x222222);

	private void town(Kingdom kingdom, Pos centre) {
		Village village = new Village(Kingdoms.nextVillageId(state), "Town", centre, 1);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
	}

	private Territory land(LandAt land) {
		return new Territory(new FakePlan(5L, new FakeSampler().land(land)), state);
	}

	private Optional<Pos> best(Territory land) {
		return new FlagSpots(land, Kingdoms.freeVillageId(state), Flags.places(state)).best(red.id, CAPITAL);
	}

	@Test
	void aKingDoesNotPlantInTheSea() {
		town(red, CAPITAL);
		Pos spot = best(land((x, z) -> x > 100 ? Land.OCEAN : Land.OTHER)).orElseThrow();
		assertTrue(spot.x() <= 100);
		assertEquals(71, spot.y());
	}

	@Test
	void aKingDoesNotTakeLandOfOthers() {
		town(red, CAPITAL);
		town(blue, CAPITAL.offset(900, 0, 0));
		Territory land = land((x, z) -> Land.OTHER);
		Pos spot = best(land).orElseThrow();
		Seat seat = Seat.planned(state, spot, Optional.of(red.id));
		assertEquals(Map.of(), LandTaken.planned(land, seat).lost());
		assertTrue(spot.x() < CAPITAL.x() + 400);
	}

	@Test
	void aKingSelectsThePlaceWithTheMostNewLand() {
		town(red, CAPITAL);
		Pos spot = best(land((x, z) -> Land.OTHER)).orElseThrow();
		assertTrue(CAPITAL.horizontalDistance(spot) > 700, "a far place has less old land: " + spot);
	}

	@Test
	void noGoodPlaceGivesNoFlag() {
		town(red, CAPITAL);
		assertEquals(Optional.empty(), best(land((x, z) -> Math.abs(x) < 250 && Math.abs(z) < 250 ? Land.OTHER : Land.OCEAN)));
	}

	@Test
	void theReportHasASpotForAKingWhoCanPlantAFlag() {
		town(red, CAPITAL);
		town(blue, CAPITAL.offset(9_000, 0, 0));
		state.villages.getFirst().treasury.deposit(KingAi.FLAG_TREASURY + 1);
		LandReport report = LandReport.of(state, land((x, z) -> Land.OTHER), 100).get();
		assertTrue(report.flagSpot(red.id).isPresent());
		assertEquals(Optional.empty(), report.flagSpot(blue.id));
	}

	@Test
	void theReportHasTheBordersOfAllKingdoms() {
		town(red, CAPITAL);
		town(blue, CAPITAL.offset(16 * 26, 0, 0));
		LandReport report = LandReport.of(state, land((x, z) -> Land.OTHER), 0).get();
		assertTrue(report.borders().commonChunks().get(Relations.key(red.id, blue.id)) > 0);
		assertTrue(Relations.base(red, blue, report.borders()) < Relations.base(red, blue, Relations.Borders.none()));
	}
}
