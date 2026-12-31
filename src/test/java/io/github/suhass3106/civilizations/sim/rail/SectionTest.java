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
		assertEquals(List.of(new Section(7, 0), new Section(7, 1), new Section(7, 2)), sections);
		assertEquals(200, sections.get(1).start(line), 1e-6);
		assertEquals(400, sections.get(1).end(line), 1e-6);
	}

	@Test
	void aThroatIsOneSection() {
		assertEquals(List.of(new Section(7, 0)), Section.of(edge(EdgeKind.THROAT, 600)));
	}

	@Test
	void theEndOfALineIsInTheLastSection() {
		RailEdge line = edge(EdgeKind.MAIN, 600);
		assertEquals(new Section(7, 0), Section.at(line, 0));
		assertEquals(new Section(7, 1), Section.at(line, 200.001));
		assertEquals(new Section(7, 2), Section.at(line, line.length()));
	}

	@Test
	void aTrainReleasesOneSectionAndKeepsTheOthers() {
		RailNetwork network = new RailNetwork();
		RailEdge line = edge(EdgeKind.MAIN, 600);
		network.edges.add(line);
		network.hold(line, 5);
		network.release(new Section(7, 0), 6);
		assertEquals(3, network.sectionHolder.size());
		network.release(new Section(7, 0), 5);
		assertEquals(2, network.sectionHolder.size());
		assertTrue(network.isHeld(7));
		network.releaseEdge(7, 5);
		assertFalse(network.isHeld(7));
	}
}
