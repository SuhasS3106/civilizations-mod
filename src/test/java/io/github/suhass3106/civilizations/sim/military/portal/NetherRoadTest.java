package io.github.suhass3106.civilizations.sim.military.portal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.portal.NetherRoad.RoadPart;
import io.github.suhass3106.civilizations.sim.military.portal.NetherRoad.Shape;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NetherRoadTest {
	static final RoadSize SIZE = new RoadSize(7, 8, 6);
	private static final Pos FIRST = new Pos(80, 64, -160);

	private static NetherRoad road(int x, int z) {
		return NetherRoad.between(3, FIRST, new Pos(x, 70, z), SIZE);
	}

	private static Set<Pos> columns(RoadPart part) {
		int depth = switch (part.shape()) {
			case STRAIGHT -> SIZE.length();
			case CORNER -> SIZE.width();
			case END -> NetherRoad.END_DEPTH;
		};
		boolean alongZ = part.rotation() % 2 == 0;
		int sizeX = alongZ ? SIZE.width() : depth;
		int sizeZ = alongZ ? depth : SIZE.width();
		Set<Pos> columns = new HashSet<>();
		for (int x = 0; x < sizeX; x++) {
			for (int z = 0; z < sizeZ; z++) {
				columns.add(part.corner().offset(x, 0, z));
			}
		}
		return columns;
	}

	@ParameterizedTest
	@CsvSource({"2000,2000", "-2000,2000", "2000,-2000", "-2000,-2000", "80,900", "900,-160", "81,-161"})
	void partsConnectWithNoHoleAndDoNotOverlap(int x, int z) {
		NetherRoad road = road(x, z);
		Set<Pos> all = new HashSet<>();
		int size = 0;
		for (RoadPart part : road.parts()) {
			Set<Pos> columns = columns(part);
			size += columns.size();
			all.addAll(columns);
		}
		assertEquals(size, all.size(), "parts overlap");
		assertCovered(all, road.firstPlace(), road.bendPlace());
		assertCovered(all, road.bendPlace(), road.secondPlace());
	}

	private static void assertCovered(Set<Pos> columns, Vec3d from, Vec3d to) {
		int steps = (int) to.subtract(from).horizontalLength();
		for (int i = 0; i <= steps; i++) {
			Vec3d place = from.lerp(to, (double) i / steps);
			for (int side = -3; side <= 3; side++) {
				boolean alongX = from.z() == to.z();
				Pos column = new Pos((int) Math.floor(place.x()) + (alongX ? 0 : side), (int) place.y() - 1,
					(int) Math.floor(place.z()) + (alongX ? side : 0));
				assertTrue(columns.contains(column), "hole at " + column);
			}
		}
	}

	@ParameterizedTest
	@CsvSource({"-2000,2000,0", "2000,2000,1", "2000,-2000,2", "-2000,-2000,3"})
	void cornerTurnsTheRoad(int x, int z, int rotation) {
		List<RoadPart> corners = road(x, z).parts().stream().filter(part -> part.shape() == Shape.CORNER).toList();
		assertEquals(1, corners.size());
		assertEquals(rotation, corners.getFirst().rotation());
	}

	@Test
	void bothEndsAreClosed() {
		List<RoadPart> parts = road(2000, 2000).parts();
		assertEquals(Shape.END, parts.getFirst().shape());
		assertEquals(Shape.END, parts.getLast().shape());
		assertEquals(2, parts.stream().filter(part -> part.shape() == Shape.END).count());
	}

	@Test
	void minecraftFindsTheEndFromThePortal() {
		for (int distance = 0; distance < 400; distance += 7) {
			NetherRoad road = road(FIRST.x() + distance, FIRST.z() + 3 * distance);
			assertTrue(Math.abs(road.firstPlace().x() - FIRST.x() / 8.0) <= 14, "first end for " + distance);
			assertTrue(Math.abs(road.secondPlace().z() - (FIRST.z() + 3 * distance) / 8.0) <= 14, "second end for " + distance);
		}
	}

	@Test
	void roadIsOneEighthOfTheDistance() {
		assertEquals((1920 + 2160) / 8.0, road(2000, 2000).length(), 16);
	}
}
