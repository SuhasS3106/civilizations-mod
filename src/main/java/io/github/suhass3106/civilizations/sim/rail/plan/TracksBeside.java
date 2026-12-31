package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record TracksBeside(List<TrackWork> work, Optional<String> obstacle) {
	public static final String TIGHT_CURVE = "a tight curve";
	public static final String OTHER_LINE = "a different line";
	private static final double CURVE_STEP = 4;
	private static final double CURVE_SLACK = 2;
	private static final double LAND_STEP = 1;

	public interface Buildings {
		Optional<String> at(int x, int z);
	}

	public static TracksBeside of(RailSpline first, int side, List<BridgeSpan> bridges, int mostTracks,
		TerrainProbe probe, Buildings buildings, LineCrossings lines) {
		List<TrackWork> work = new ArrayList<>(List.of(TrackWork.of(first, RailEdge.FIRST_TRACK, side, bridges, probe)));
		for (int track = 1; track < mostTracks; track++) {
			RailSpline beside = first.beside(track * side * RailEdge.TRACK_GAP);
			Optional<String> obstacle = lines.areCrossedSafely(beside, List.of(0.0)) ? obstacle(first, beside, buildings)
				: Optional.of(OTHER_LINE);
			if (obstacle.isPresent()) {
				return new TracksBeside(List.copyOf(work), obstacle);
			}
			work.add(TrackWork.of(first, track, side, bridges, probe));
		}
		return new TracksBeside(List.copyOf(work), Optional.empty());
	}

	private static Optional<String> obstacle(RailSpline first, RailSpline beside, Buildings buildings) {
		if (isTight(first) || isTight(beside)) {
			return Optional.of(TIGHT_CURVE);
		}
		for (double s = 0; s <= beside.length(); s += LAND_STEP) {
			Vec3d centre = beside.sampleAt(s);
			Vec3d edge = beside.right(s).scale(RailColumns.HALF_WIDTH);
			for (Vec3d at : List.of(centre.subtract(edge), centre, centre.add(edge))) {
				Optional<String> building = buildings.at((int) Math.floor(at.x()), (int) Math.floor(at.z()));
				if (building.isPresent()) {
					return building;
				}
			}
		}
		return Optional.empty();
	}

	private static boolean isTight(RailSpline spline) {
		return StationGeometry.minRadius(spline, CURVE_STEP) < LineBrief.MIN_RADIUS_SIDE_BY_SIDE - CURVE_SLACK;
	}
}
