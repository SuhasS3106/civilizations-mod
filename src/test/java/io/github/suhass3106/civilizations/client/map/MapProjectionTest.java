package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MapProjectionTest {
	@Test
	void aPlaceOnTheScreenIsTheSamePlaceInTheWorld() {
		for (int rotation = 0; rotation < MapCameraState.ROTATIONS; rotation++) {
			MapProjection projection = new MapProjection(rotation, 100, -40, 60, 70, 0.25f);
			double x = projection.screenX(340, -512);
			double y = projection.screenY(340, -512);
			assertEquals(340, projection.worldX(x, y), 1e-6);
			assertEquals(-512, projection.worldZ(x, y), 1e-6);
		}
	}
}
