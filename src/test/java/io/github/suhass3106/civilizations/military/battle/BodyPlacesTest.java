package io.github.suhass3106.civilizations.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class BodyPlacesTest {
	private static final Vec3d CENTRE = new Vec3d(100, 64, 200);
	private static final Vec3d EAST = new Vec3d(1, 0, 0);

	@Test
	void noTwoSoldiersGetTheSamePlace() {
		List<Vec3d> places = BodyPlaces.rows(CENTRE, EAST, 4, 120);
		for (int i = 0; i < places.size(); i++) {
			for (int j = i + 1; j < places.size(); j++) {
				assertTrue(places.get(i).subtract(places.get(j)).length() >= BodyPlaces.SPACE - 1e-9);
			}
		}
	}

	@Test
	void theFirstRowIsAtTheDistanceAndTheOthersAreBehindIt() {
		List<Vec3d> places = BodyPlaces.rows(CENTRE, EAST, 4, BodyPlaces.ROW + 1);
		assertEquals(104, places.getFirst().x(), 1e-9);
		assertEquals(104 + BodyPlaces.SPACE, places.getLast().x(), 1e-9);
		assertEquals(200, places.getLast().z(), 1e-9);
	}

	@Test
	void reserveComesFromTheFirstHiddenPlace() {
		Vec3d place = BodyPlaces.entrance(CENTRE, EAST, p -> p.x() >= 110, p -> true);
		assertEquals(112, place.x(), 1e-9);
	}

	@Test
	void reserveWithNoHiddenPlaceComesFromTheBorder() {
		Vec3d place = BodyPlaces.entrance(CENTRE, EAST, p -> false, p -> p.x() < 130);
		assertEquals(128, place.x(), 1e-9);
	}

	@Test
	void bodyIsNotNearerThanTheDistanceToAPlayer() {
		Vec3d player = new Vec3d(90, 70, 200);
		Vec3d place = BodyPlaces.awayFrom(CENTRE, EAST, List.of(player), 64, p -> true);
		assertTrue(player.subtract(place).horizontalLength() >= 64);
		assertEquals(CENTRE, BodyPlaces.awayFrom(CENTRE, EAST, List.of(), 64, p -> true));
	}
}
