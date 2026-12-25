package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoverTest {
	private static final Vec3d DANGER = new Vec3d(0.5, 0, 40.5);
	private static final Vec3d MIDDLE = new Vec3d(0.5, 0, 0.5);

	private record Wall(double z, double top) implements SquadGround {
		@Override
		public boolean canStand(Vec3d place) {
			return Math.floor(place.z()) != z;
		}

		@Override
		public boolean narrow(Vec3d place) {
			return false;
		}

		@Override
		public double height(Vec3d place) {
			return 0;
		}

		@Override
		public boolean hides(Vec3d place, Vec3d danger, double height) {
			return Math.floor(place.z()) == z - 1 && height <= top;
		}
	}

	@Test
	void coverIsBetweenTheSquadAndTheDanger() {
		List<Vec3d> places = Cover.search(new Wall(4, 1), MIDDLE, DANGER, Cover.RADIUS);
		assertTrue(!places.isEmpty() && places.stream().allMatch(place -> place.z() == 3.5), places.toString());
	}

	@Test
	void eachSoldierGetsADifferentPlace() {
		List<Vec3d> places = Cover.search(new Wall(4, 1), MIDDLE, DANGER, Cover.RADIUS);
		assertEquals(places.size(), new HashSet<>(places).size());
		assertEquals(12, places.size());
	}

	@Test
	void highWallIsAlsoCover() {
		assertEquals(12, Cover.search(new Wall(4, 3), MIDDLE, DANGER, Cover.RADIUS).size());
	}

	@Test
	void openGroundHasNoCover() {
		assertTrue(Cover.search(new Wall(30, 3), MIDDLE, DANGER, Cover.RADIUS).isEmpty());
	}
}
