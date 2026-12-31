package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SectionTest {
	private static RailEdge edge(EdgeKind kind, double length) {
		return new RailEdge(7, kind, 1, 2, List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(length, 64, 0))));
	}

	@Test
	void aLineOf600BlocksHasThreeEqualSections() {
		RailEdge line = edge(EdgeKind.MAIN, 600);
		List<Section> sections = Section.of(line);
		assertEquals(List.of(new Section(7, 0, 0), new Section(7, 0, 1), new Section(7, 0, 2)), sections);
		assertEquals(200, sections.get(1).start(line), 1e-6);
		assertEquals(400, sections.get(1).end(line), 1e-6);
	}

	@Test
	void aThroatIsOneSectionForEachPlaceOfTheGate() {
		RailEdge throat = edge(EdgeKind.THROAT, 600);
		assertEquals(List.of(new Section(7, 0, 0)), Section.of(throat));
		assertEquals(List.of(new Section(7, 0, 0)), Section.of(throat, -2));
	}

	@Test
	void theCurveInFrontOfAPlatformIsAWayOfItsOwn() {
		RailEdge throat = new RailEdge(7, EdgeKind.THROAT, 1, 1, List.of(
			CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(40, 64, 0)),
			CubicBezier3D.line(new Vec3d(40, 64, 0), new Vec3d(70, 64, 0))));
		assertEquals(Section.way(throat, 2), Section.at(throat, 2, 30));
		assertEquals(new Section(7, 0, 0), Section.at(throat, 2, 60));
	}

	@Test
	void eachTrackHasItsOwnSections() {
		RailEdge line = edge(EdgeKind.MAIN, 600);
		line.tracks = 2;
		assertEquals(6, Section.of(line).size());
		assertEquals(List.of(new Section(7, 1, 0), new Section(7, 1, 1), new Section(7, 1, 2)), Section.of(line, 1));
		assertEquals(new Section(7, 1, 1), Section.at(line, 1, 300));
	}

	@Test
	void theEndOfALineIsInTheLastSection() {
		RailEdge line = edge(EdgeKind.MAIN, 600);
		assertEquals(new Section(7, 0, 0), Section.at(line, 0, 0));
		assertEquals(new Section(7, 0, 1), Section.at(line, 0, 200.001));
		assertEquals(new Section(7, 0, 2), Section.at(line, 0, line.length()));
	}

	@Test
	void aTrainReleasesOneSectionAndKeepsTheOthers() {
		RailNetwork network = new RailNetwork();
		RailEdge line = edge(EdgeKind.MAIN, 600);
		network.edges.add(line);
		network.hold(line, 5);
		network.release(new Section(7, 0, 0), 6);
		assertEquals(3, network.sectionHolder.size());
		network.release(new Section(7, 0, 0), 5);
		assertEquals(2, network.sectionHolder.size());
		assertTrue(network.isHeld(7));
		network.releaseEdge(7, 5);
		assertFalse(network.isHeld(7));
	}
}
