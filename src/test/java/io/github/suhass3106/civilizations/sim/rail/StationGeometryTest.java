package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StationGeometryTest {
	private static final int[] LEVEL_5_ROWS = {8, 11, 23, 26, 29};

	private static List<TrackPort> levelFiveLocalPorts() {
		List<TrackPort> ports = new ArrayList<>();
		for (int i = 0; i < LEVEL_5_ROWS.length; i++) {
			ports.add(new TrackPort(new Pos(52, 1, LEVEL_5_ROWS[i]), CardinalDir.EAST, i, false));
			ports.add(new TrackPort(new Pos(0, 1, LEVEL_5_ROWS[i]), CardinalDir.WEST, i, false));
		}
		return ports;
	}

	private static List<WorldPort> levelFive() {
		return StationGeometry.worldPorts(levelFiveLocalPorts(), new Pos(0, 64, 0));
	}

	private static JunctionSpec east(List<JunctionSpec> nodes) {
		return nodes.stream().filter(n -> n.outward() == CardinalDir.EAST).findFirst().orElseThrow();
	}

	private static WorldPort port(List<WorldPort> ports, CardinalDir outward, int track) {
		return ports.stream().filter(p -> p.outward() == outward && p.trackIndex() == track).findFirst().orElseThrow();
	}

	private static RailSpline throat(int track) {
		List<WorldPort> ports = levelFive();
		JunctionSpec node = east(StationGeometry.junctions(ports));
		return new RailSpline(StationGeometry.throatSegments(port(ports, CardinalDir.EAST, track),
			port(ports, CardinalDir.WEST, track), node));
	}

	@Test
	void worldPortIsTheCentreOfTheRailCell() {
		WorldPort p = levelFive().get(0);
		assertEquals(new Vec3d(52.5, 65, 8.5), p.position());
	}

	@Test
	void nodeIsFortyPastTheTrackEnd() {
		assertEquals(52.5 + 40, east(StationGeometry.junctions(levelFive())).position().x(), 1e-9);
	}

	@Test
	void junctionsAreSortedByOutward() {
		List<JunctionSpec> nodes = StationGeometry.junctions(levelFive());
		assertEquals(List.of(CardinalDir.EAST, CardinalDir.WEST), nodes.stream().map(JunctionSpec::outward).toList());
		assertEquals(0.5 - 40, nodes.get(1).position().x(), 1e-9);
	}

	@Test
	void nodeIsCentredOnTheTrackGroup() {
		JunctionSpec node = east(StationGeometry.junctions(levelFive()));
		assertEquals((8.5 + 29.5) / 2, node.position().z(), 1e-9);
		assertEquals(65, node.position().y(), 1e-9);
	}

	@Test
	void nodesFollowRotation() {
		List<TrackPort> rotated = new ArrayList<>();
		for (TrackPort p : levelFiveLocalPorts()) {
			CardinalDir outward = p.outward().rotate(1);
			rotated.add(new TrackPort(new Pos(-p.localPos().z(), 1, p.localPos().x()), outward, p.trackIndex(), p.passing()));
		}
		List<JunctionSpec> nodes = StationGeometry.junctions(StationGeometry.worldPorts(rotated, new Pos(0, 64, 0)));
		assertEquals(2, nodes.size());
		assertEquals(nodes.get(0).position().x(), nodes.get(1).position().x(), 1e-9);
		assertTrue(Math.abs(nodes.get(0).position().z() - nodes.get(1).position().z()) > 100);
		assertEquals(Set.of(CardinalDir.NORTH, CardinalDir.SOUTH),
			Set.of(nodes.get(0).outward(), nodes.get(1).outward()));
	}

	@Test
	void throatStartsAtTheNodeAndEndsAtThePlatformMiddle() {
		RailSpline s = throat(0);
		Vec3d start = s.sampleAt(0);
		Vec3d end = s.sampleAt(s.length());
		assertEquals(92.5, start.x(), 1e-6);
		assertEquals(19.0, start.z(), 1e-6);
		assertEquals(26.5, end.x(), 1e-6);
		assertEquals(8.5, end.z(), 1e-6);
	}

	@Test
	void throatLeavesTheNodeAlongTheAxis() {
		Vec3d tangent = throat(2).tangentAt(0);
		assertEquals(-1, tangent.x(), 1e-6);
		assertEquals(0, tangent.z(), 1e-6);
	}

	@Test
	void throatIsSmoothAtTheJoint() {
		RailSpline s = throat(0);
		double joint = s.segments().size() == 2 ? new RailSpline(List.of(s.segments().get(0))).length() : 0;
		Vec3d before = s.tangentAt(joint - 1e-4);
		Vec3d after = s.tangentAt(joint + 1e-4);
		assertTrue(before.subtract(after).length() < 1e-3);
	}

	@Test
	void outerThroatCurveRadiusIsAtLeast24() {
		double radius = StationGeometry.minRadius(throat(4), 0.5);
		assertTrue(radius >= 24, "minimum radius " + radius);
	}

	@Test
	void minRadiusOfAStraightLineIsInfinite() {
		RailSpline line = new RailSpline(List.of(CubicBezier3D.line(Vec3d.ZERO, new Vec3d(10, 0, 0))));
		assertEquals(Double.POSITIVE_INFINITY, StationGeometry.minRadius(line, 0.5));
	}

	@Test
	void theReservedLandHoldsTheBedOfEachPlaceOfTheGate() {
		List<WorldPort> ports = levelFive();
		for (JunctionSpec gate : StationGeometry.junctions(ports)) {
			Set<Pos> reserved = StationGeometry.reservedColumns(ports, gate);
			RailNode node = new RailNode(1, gate.position(), gate.outward(), 1, 1);
			for (int place = -Gate.OUTERMOST; place <= Gate.OUTERMOST; place++) {
				for (double side : List.of(-3.5, 3.5)) {
					Vec3d at = Gate.position(node, place);
					assertTrue(reserved.contains(new Pos((int) Math.floor(at.x()), 0, (int) Math.floor(at.z() + side))),
						gate.outward() + " " + place);
				}
			}
		}
	}

	@Test
	void reservedColumnsCoverTheGap() {
		List<WorldPort> ports = levelFive();
		JunctionSpec node = east(StationGeometry.junctions(ports));
		Set<Pos> reserved = StationGeometry.reservedColumns(ports, node);
		assertTrue(reserved.contains(new Pos(92, 0, 19)));
		assertTrue(reserved.contains(new Pos(52, 0, 8)));
		assertTrue(reserved.contains(new Pos(70, 0, 6)));
		assertTrue(reserved.contains(new Pos(70, 0, 31)));
		assertFalse(reserved.contains(new Pos(70, 0, 32)));
		assertFalse(reserved.contains(new Pos(51, 0, 19)));
		assertFalse(reserved.contains(new Pos(93, 0, 19)));
		assertFalse(reserved.contains(new Pos(-10, 0, 19)));
	}
}
