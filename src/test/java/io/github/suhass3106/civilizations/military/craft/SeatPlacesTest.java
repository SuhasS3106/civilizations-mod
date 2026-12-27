package io.github.suhass3106.civilizations.military.craft;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.military.craft.SeatPlaces.SeatPlace;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SeatPlacesTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final double MARGIN = 1.0;
	private static final double MINIMUM_APART = 0.5;

	@Test
	void everySeatOfEveryUnitHasAPlace() {
		for (UnitType unit : CATALOG.units()) {
			List<String> seats = Crew.seats(unit);
			if (seats.isEmpty()) {
				continue;
			}
			String model = unit.body().model();
			for (String seat : seats) {
				Optional<SeatPlace> found = SeatPlaces.of(model, seat);
				assertTrue(found.isPresent(), "Missing seat place for " + unit.id() + " (" + model + ") seat " + seat);
			}
		}
	}

	@Test
	void noSeatIsOutsideTheVehicle() {
		for (UnitType unit : CATALOG.units()) {
			List<String> seats = Crew.seats(unit);
			if (seats.isEmpty()) {
				continue;
			}
			String model = unit.body().model();
			double halfLength = unit.body().length() / 2.0 + MARGIN;
			double halfWidth = unit.body().width() / 2.0 + MARGIN;
			for (String seat : seats) {
				SeatPlace place = SeatPlaces.of(model, seat).orElseThrow();
				assertTrue(Math.abs(place.place().z()) <= halfLength,
					unit.id() + " " + seat + " z=" + place.place().z() + " exceeds " + halfLength);
				assertTrue(Math.abs(place.place().x()) <= halfWidth,
					unit.id() + " " + seat + " x=" + place.place().x() + " exceeds " + halfWidth);
			}
		}
	}

	@Test
	void twoSeatsAreNotAtTheSamePlace() {
		for (UnitType unit : CATALOG.units()) {
			List<String> seats = Crew.seats(unit);
			if (seats.size() < 2) {
				continue;
			}
			String model = unit.body().model();
			List<Vec3d> places = new ArrayList<>();
			for (String seat : seats) {
				places.add(SeatPlaces.of(model, seat).orElseThrow().place());
			}
			for (int i = 0; i < places.size(); i++) {
				for (int j = i + 1; j < places.size(); j++) {
					double distance = places.get(i).subtract(places.get(j)).length();
					assertTrue(distance >= MINIMUM_APART,
						unit.id() + " seats " + seats.get(i) + " and " + seats.get(j) + " are only " + distance + " apart");
				}
			}
		}
	}
}
