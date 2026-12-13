package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MapCameraStateTest {
	@Test
	void rotationsCycleThroughAllFourDirections() {
		MapCameraState cam = new MapCameraState();
		assertEquals(0, cam.rotation());
		assertEquals("N", cam.compassLabel());
		cam.rotateClockwise();
		assertEquals("E", cam.compassLabel());
		cam.rotateClockwise();
		assertEquals("S", cam.compassLabel());
		cam.rotateClockwise();
		assertEquals("W", cam.compassLabel());
		cam.rotateClockwise();
		assertEquals("N", cam.compassLabel());
		cam.rotateCounterClockwise();
		assertEquals("W", cam.compassLabel());
	}

	@Test
	void zoomAndPanClampAndReset() {
		MapCameraState cam = new MapCameraState();
		for (int i = 0; i < 10; i++) {
			cam.zoomIn();
		}
		assertEquals(MapCameraState.MAX_ZOOM, cam.zoom());
		for (int i = 0; i < 20; i++) {
			cam.zoomOut();
		}
		assertEquals(MapCameraState.MIN_ZOOM, cam.zoom());

		cam.panByScreenDelta(-1000, -1000, 1.0f, 12.0f);
		assertEquals(12.0f, cam.panX());
		assertEquals(12.0f, cam.panZ());
		cam.reset();
		assertEquals(MapCameraState.DEFAULT_ZOOM, cam.zoom());
		assertEquals(0.0f, cam.panX());
		assertEquals(0.0f, cam.panZ());
	}

	@Test
	void forwardAndInverseRotationsCancel() {
		double dx = 7.5;
		double dz = -3.25;
		for (int rot = 0; rot < 4; rot++) {
			double rx = MapCameraState.rotateX(rot, dx, dz);
			double rz = MapCameraState.rotateZ(rot, dx, dz);
			assertEquals(dx, MapCameraState.unrotateX(rot, rx, rz), 1e-9);
			assertEquals(dz, MapCameraState.unrotateZ(rot, rx, rz), 1e-9);
		}
	}
}
