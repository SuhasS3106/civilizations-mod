package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TracksBesideTest {
	private static final RailSpline EAST = new RailSpline(List.of(
		CubicBezier3D.line(new Vec3d(0.5, 64, 0.5), new Vec3d(200.5, 64, 0.5))));
	private static final TracksBeside.Buildings NO_BUILDINGS = (x, z) -> Optional.empty();

	private static TracksBeside survey(RailSpline first, TracksBeside.Buildings buildings) {
		return TracksBeside.of(first, 1, List.of(), 5, FakeTerrain.flat(), buildings, LineCrossings.NONE);
	}

	@Test
	void openLandHasRoomForFiveTracksOfTheSameWork() {
		TracksBeside beside = survey(EAST, NO_BUILDINGS);
		assertEquals(5, beside.work().size());
		beside.work().forEach(work -> assertEquals(200, work.length(), 1e-6));
		assertTrue(beside.obstacle().isEmpty());
	}

	@Test
	void aHouseBesideTheThirdTrackLeavesRoomForTwo() {
		TracksBeside beside = survey(EAST, (x, z) -> x == 100 && z == 10 ? Optional.of("house") : Optional.empty());
		assertEquals(2, beside.work().size());
		assertEquals(Optional.of("house"), beside.obstacle());
	}

	@Test
	void aTightCurveKeepsASingleTrack() {
		double handle = 24 * 0.5523;
		RailSpline bend = new RailSpline(List.of(new CubicBezier3D(new Vec3d(0, 64, 0), new Vec3d(handle, 64, 0),
			new Vec3d(24, 64, 24 - handle), new Vec3d(24, 64, 24))));
		TracksBeside beside = survey(bend, NO_BUILDINGS);
		assertEquals(1, beside.work().size());
		assertEquals(Optional.of(TracksBeside.TIGHT_CURVE), beside.obstacle());
	}
}
