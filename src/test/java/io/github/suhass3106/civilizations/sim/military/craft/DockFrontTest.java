package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DockFrontTest {
	private static final int WIDTH = 32;
	private static final int DEPTH = 24;

	private static Set<Pos> footprint(int rotation) {
		Set<Pos> columns = new HashSet<>();
		for (int x = 0; x < WIDTH; x++) {
			for (int z = 0; z < DEPTH; z++) {
				columns.add(switch (rotation) {
					case 1 -> new Pos(-z, 0, x);
					case 2 -> new Pos(-x, 0, -z);
					case 3 -> new Pos(z, 0, -x);
					default -> new Pos(x, 0, z);
				});
			}
		}
		return columns;
	}

	private static Vec3d firstBerth(int rotation) {
		return DockFront.of(footprint(rotation), rotation).berth(0, 60).position();
	}

	@Test
	void shipsLieInFrontOfTheNorthSideOfTheTemplate() {
		assertEquals(new Vec3d(16, 60, -5), firstBerth(0));
		assertEquals(new Vec3d(6, 60, 16), firstBerth(1));
		assertEquals(new Vec3d(-15, 60, 6), firstBerth(2));
		assertEquals(new Vec3d(-5, 60, -15), firstBerth(3));
	}

	@Test
	void aShipLiesAlongTheFront() {
		CraftMotion berth = DockFront.of(footprint(0), 0).berth(0, 60);
		assertEquals(1, Math.abs(Heading.forward(berth.yaw(), 0).x()), 1e-9);
	}

	@Test
	void theSecondShipDoesNotTouchTheFirst() {
		DockFront front = DockFront.of(footprint(0), 0);
		assertTrue(front.berth(0, 0).position().subtract(front.berth(1, 0).position()).horizontalLength() > 7);
	}

	@Test
	void wideShipsTouchNeitherTheDockNorEachOther() {
		DockFront front = DockFront.of(footprint(0), 0);
		double carrier = -front.berth(List.of(), 38, 60).position().z();
		double cruiser = -front.berth(List.of(38.0), 7, 60).position().z();
		assertTrue(carrier - 19 >= 1, "distance from the dock " + (carrier - 19));
		assertTrue(cruiser - 3.5 >= carrier + 19 + 1, "carrier " + carrier + ", cruiser " + cruiser);
	}

	@Test
	void soundingsStayInFrontOfTheDock() {
		assertTrue(DockFront.of(footprint(0), 0).soundings().stream()
			.allMatch(at -> at.z() < 0 && at.x() > 0 && at.x() < WIDTH));
	}
}
