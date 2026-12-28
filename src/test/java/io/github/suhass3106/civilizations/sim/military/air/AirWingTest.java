package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.HighParts;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AirWingTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final double RUNWAY_HALF_WIDTH = 5;

	private static UnitType unit(String name) {
		return CATALOG.unit("civilizations:" + name).orElseThrow();
	}

	private static List<DeckSpot> places(UnitType ship) {
		return ship.body().deck().orElseThrow().places();
	}

	private static CivWorldState withWing(UnitType ship) {
		CivWorldState state = new CivWorldState();
		Craft craft = DebugCraft.give(state, ship, Optional.empty(), CraftMotion.at(new Vec3d(0, 62, 0), 90));
		AirWing.embark(state, CATALOG, craft, ship, Optional.empty());
		return state;
	}

	@ParameterizedTest
	@CsvSource({"aircraft_carrier, fighter, 5, 0", "jet_carrier, jet_fighter, 7, 1"})
	void eachPlaceHasARealAircraft(String ship, String fighter, int fighters, int helicopters) {
		List<Craft> crafts = withWing(unit(ship)).military.crafts;
		List<Craft> wing = crafts.subList(1, crafts.size());
		assertEquals(fighters, wing.stream().filter(craft -> craft.typeId.equals("civilizations:" + fighter)).count());
		assertEquals(helicopters, wing.stream().filter(craft -> craft.typeId.equals("civilizations:helicopter")).count());
		assertEquals(places(unit(ship)).size(), wing.stream().map(craft -> craft.deckPlace).distinct().count());
		assertTrue(wing.stream().allMatch(craft -> !craft.stowed && craft.isForEverybody() && craft.fuel > 0));
	}

	@Test
	void aShipWithoutAFlightDeckHasNoAircraft() {
		assertEquals(1, withWing(unit("cruiser")).military.crafts.size());
	}

	@ParameterizedTest
	@CsvSource({"aircraft_carrier, bomber", "jet_carrier, jet_bomber"})
	void theLargestAircraftFitsOnEachPlace(String shipName, String aircraftName) {
		UnitType ship = unit(shipName);
		UnitType aircraft = unit(aircraftName);
		double wide = aircraft.body().width();
		double deep = aircraft.body().length();
		List<DeckSpot> places = places(ship);
		for (DeckSpot place : places) {
			assertTrue(Math.abs(place.across()) - wide / 2 >= RUNWAY_HALF_WIDTH, "on the runway: " + place);
			assertTrue(Math.abs(place.across()) + wide / 2 <= ship.body().width() / 2, "over the side: " + place);
			assertTrue(places.stream().filter(other -> !other.equals(place)).allMatch(other ->
				Math.abs(other.across() - place.across()) >= wide || Math.abs(other.along() - place.along()) >= deep),
				"on another place: " + place);
			assertTrue(HighParts.of(ship.id()).stream().noneMatch(part ->
				place.along() + deep / 2 > part.back() && place.along() - deep / 2 < part.front()
					&& place.across() + wide / 2 > part.left() && place.across() - wide / 2 < part.right()),
				"in the island: " + place);
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"aircraft_carrier", "jet_carrier"})
	void eachPlaceOnTheDeckIsAboveAPartToClick(String ship) {
		CraftShape shape = CraftShape.of(unit(ship));
		double half = shape.partWidth() / 2;
		assertTrue(shape.partHeight() < shape.deck().orElseThrow().height());
		for (double along = -shape.length() / 2.0 + 0.5; along < shape.length() / 2.0; along++) {
			for (double across = -shape.width() / 2 + 0.5; across < shape.width() / 2; across++) {
				DeckSpot spot = new DeckSpot(along, across);
				boolean covered = false;
				for (int part = 0; part < shape.partCount(); part++) {
					DeckSpot middle = shape.partSpot(part);
					covered |= Math.abs(middle.along() - spot.along()) <= half
						&& Math.abs(middle.across() - spot.across()) <= half;
				}
				assertTrue(covered, "no part at " + spot);
			}
		}
	}
}
