package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PassingPlacesTest {
	private static final double LENGTH = 2400;
	private static final RailSpline LEVEL = line(0);
	private static final TracksBeside.Buildings NO_BUILDINGS = (x, z) -> Optional.empty();

	private static RailSpline line(double climb) {
		return new RailSpline(List.of(
			CubicBezier3D.line(new Vec3d(0.5, 64, 0.5), new Vec3d(LENGTH + 0.5, 64 + climb, 0.5))));
	}

	private static Joined find(RailSpline line, List<BridgeSpan> bridges, TracksBeside.Buildings buildings) {
		return PassingPlaces.of(line, 1, bridges, FakeTerrain.flat(), buildings, LineCrossings.NONE);
	}

	private static List<Range> places(Joined joined) {
		List<Range> joints = joined.joints().ranges();
		return IntStream.range(1, joints.size())
			.mapToObj(next -> new Range(joints.get(next - 1).end(), joints.get(next).start())).toList();
	}

	@Test
	void aLongSingleLineGetsAPlaceAboutEachEightHundredBlocks() {
		List<Range> places = places(find(LEVEL, List.of(), NO_BUILDINGS));
		assertEquals(2, places.size());
		assertEquals(800, (places.get(0).start() + places.get(0).end()) / 2, 1e-6);
		assertEquals(1600, (places.get(1).start() + places.get(1).end()) / 2, 1e-6);
		places.forEach(place -> assertTrue(place.end() - place.start() >= PassingPlaces.LONGEST_TRAIN));
	}

	@Test
	void aShortLineNeedsNoPlace() {
		assertEquals(0, PassingPlaces.wanted(600));
		assertEquals(1, PassingPlaces.wanted(1600));
	}

	@Test
	void aPlaceMovesAwayFromABridge() {
		BridgeSpan bridge = new BridgeSpan(780, 820, CardinalDir.EAST, 64, BridgeStyle.CANTILEVER);
		Range first = places(find(LEVEL, List.of(bridge), NO_BUILDINGS)).getFirst();
		assertTrue(first.start() > 820 || first.end() < 780, first.toString());
	}

	@Test
	void aPlaceMovesAwayFromAHouse() {
		Range first = places(find(LEVEL, List.of(), (x, z) -> x >= 798 && x <= 803 && z == 4 ? Optional.of("house")
			: Optional.empty())).getFirst();
		assertTrue(first.start() > 800 || first.end() < 800, first.toString());
	}

	@Test
	void aSteepLineHasNoPlace() {
		assertEquals(Joined.NONE, find(line(0.035 * LENGTH), List.of(), NO_BUILDINGS));
	}

	@Test
	void onlyThePlacesCostMoreTrack() {
		Joined found = find(LEVEL, List.of(), NO_BUILDINGS);
		double added = TrackWork.sum(found.work()).length();
		assertTrue(added > 2 * PassingPlaces.LONGEST_TRAIN && added < 2 * 260, "added " + added + " with " + found);
	}
}
