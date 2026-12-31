package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class JunctionPlacesTest {
	private static final double LENGTH = 1000;
	private static final Vec3d NORTH_OF_THE_MIDDLE = new Vec3d(500, 64, -400);

	private static RailEdge line(double climb) {
		return new RailEdge(1, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0.5, 64, 0.5), new Vec3d(LENGTH + 0.5, 64 + climb, 0.5))));
	}

	private static List<JunctionPlaces.Place> find(RailEdge line, boolean towardTheStart) {
		return JunctionPlaces.of(line, NORTH_OF_THE_MIDDLE, towardTheStart, FakeTerrain.flat());
	}

	@Test
	void theFirstPlaceIsAheadOfTheOtherStationAndLooksAtTheBranch() {
		JunctionPlaces.Place first = find(line(0), false).getFirst();
		assertTrue(first.s() > 500 && first.s() < 800, first.toString());
		assertEquals(CardinalDir.WEST, first.end().outward());
		assertEquals(CardinalDir.EAST, find(line(0), true).getFirst().end().outward());
	}

	@Test
	void thePlacesAreApartSoThatTheirPricesDiffer() {
		List<JunctionPlaces.Place> places = find(line(0), false);
		assertEquals(3, places.size());
		assertTrue(Math.abs(places.get(0).s() - places.get(1).s()) >= 100);
	}

	@Test
	void aSteepLineHasNoPlace() {
		assertTrue(find(line(0.035 * LENGTH), false).isEmpty());
	}

	@Test
	void noPlaceIsOnABridge() {
		RailEdge line = line(0);
		line.bridges = List.of(new BridgeSpan(100, 900, CardinalDir.EAST, 64, BridgeStyle.CANTILEVER));
		find(line, false).forEach(place -> assertTrue(place.s() < 100 || place.s() > 900, place.toString()));
	}

	@Test
	void theSharedTrackIsTheOldTrackFromThePlaceToTheStation() {
		RailEdge line = line(0);
		JunctionPlaces.Place place = find(line, false).getFirst();
		RailSpline shared = new RailSpline(JunctionPlaces.sharedTrack(line, place, false));
		assertEquals(LENGTH - place.s(), shared.length(), 0.1);
		assertEquals(0, shared.sampleAt(0).horizontalDistance(place.end().position()), 1e-3);
		assertEquals(0, shared.sampleAt(shared.length()).horizontalDistance(new Vec3d(LENGTH + 0.5, 64, 0.5)), 1e-3);
		RailSpline back = new RailSpline(JunctionPlaces.sharedTrack(line, place, true));
		assertEquals(place.s(), back.length(), 0.1);
		assertEquals(0, back.sampleAt(back.length()).horizontalDistance(new Vec3d(0.5, 64, 0.5)), 1e-3);
	}
}
