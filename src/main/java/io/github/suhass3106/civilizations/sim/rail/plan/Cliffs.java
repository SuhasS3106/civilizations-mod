package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

final class Cliffs {
	static final String IN_FRONT_OF_A_STATION = "the ground drops too steeply in front of a station";
	private static final double LOOK_AHEAD = 96;
	private static final double STEP = 4;

	private Cliffs() {
	}

	static boolean areInFrontOfAStation(LineBrief brief) {
		return Stream.of(brief.from(), brief.to()).anyMatch(station -> isInFrontOf(station, brief.probe()));
	}

	private static boolean isInFrontOf(JunctionSpec station, TerrainProbe probe) {
		return DoubleStream.iterate(RailSplineFitter.LEAD_OUT, ahead -> ahead <= LOOK_AHEAD, ahead -> ahead + STEP)
			.anyMatch(ahead -> {
				Vec3d at = station.position().add(station.outward().vector().scale(ahead));
				double lowestTrack = at.y() - TrackHeights.steepestClimbFromLevel(ahead - RailSplineFitter.LEAD_OUT);
				int ground = probe.groundY((int) Math.floor(at.x()), (int) Math.floor(at.z()));
				return lowestTrack - ground > RailColumns.HIGHEST_BANK;
			});
	}
}
