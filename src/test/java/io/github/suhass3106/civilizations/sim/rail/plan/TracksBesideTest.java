package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Joints;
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
	void aNarrowBridgeCanStayWhenTheTracksJoinOnIt() {
		RailSpline first = new RailSpline(List.of(
			CubicBezier3D.line(new Vec3d(0.5, 64, 0.5), new Vec3d(600.5, 64, 0.5))));
		List<BridgeSpan> bridge = List.of(new BridgeSpan(280, 320, CardinalDir.EAST, 64, BridgeStyle.CANTILEVER));
		TracksBeside beside = TracksBeside.of(first, 1, bridge, 2, FakeTerrain.flat(), NO_BUILDINGS, LineCrossings.NONE)
			.upgrade(first, 1, bridge, FakeTerrain.flat(), new TracksBeside.OldTracks(1, Joints.NONE));
		assertEquals(1, beside.overOldBridges().joints().ranges().size());
		assertTrue(beside.overOldBridges().joints().ranges().getFirst().contains(300));
		assertTrue(beside.overOldBridges().work().get(1).length() < beside.work().get(1).length());
		assertEquals(0, beside.overOldBridges().work().get(1).cantileverLength());
	}

	@Test
	void aLineWithoutABridgeHasOnlyTheWideOffer() {
		TracksBeside beside = survey(EAST, NO_BUILDINGS)
			.upgrade(EAST, 1, List.of(), FakeTerrain.flat(), new TracksBeside.OldTracks(1, Joints.NONE));
		assertEquals(Joined.NONE, beside.overOldBridges());
		assertEquals(200, beside.work().get(1).length(), 1e-6);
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
