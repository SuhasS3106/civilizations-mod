package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.client.map.MapProjection.Box;
import io.github.suhass3106.civilizations.client.map.PlayerMarker.Spot;
import org.junit.jupiter.api.Test;

class PlayerMarkerTest {
	private static final Box FRAME = new Box(100, 50, 300, 250);
	private static final float SOUTH = 0;
	private static final float WEST = 90;

	private static MapProjection projection(int rotation) {
		return new MapProjection(rotation, 1000, -500, 200, 150, 0.5f);
	}

	private static void assertSpot(int x, int y, double pointX, double pointY, Spot spot) {
		assertEquals(x, spot.x());
		assertEquals(y, spot.y());
		assertEquals(pointX, spot.pointX(), 0.001);
		assertEquals(pointY, spot.pointY(), 0.001);
	}

	@Test
	void theMarkerStandsAtThePlayerAndPointsWhereThePlayerLooks() {
		assertSpot(210, 140, 0, 1, PlayerMarker.spot(FRAME, projection(0), 1020, -520, SOUTH));
		assertSpot(210, 140, -1, 0, PlayerMarker.spot(FRAME, projection(0), 1020, -520, WEST));
	}

	@Test
	void theMarkerTurnsWithTheMap() {
		assertSpot(190, 140, 0, -1, PlayerMarker.spot(FRAME, projection(2), 1020, -480, SOUTH));
	}

	@Test
	void aPlayerOutsideTheMapShowsAtTheEdgeAndTheMarkerPointsOut() {
		Spot spot = PlayerMarker.spot(FRAME, projection(0), 5000, -500, SOUTH);
		assertEquals(150, spot.y());
		assertTrue(spot.x() > 280 && spot.x() < 300);
		assertEquals(1, spot.pointX(), 0.001);
		assertEquals(0, spot.pointY(), 0.001);
	}
}
