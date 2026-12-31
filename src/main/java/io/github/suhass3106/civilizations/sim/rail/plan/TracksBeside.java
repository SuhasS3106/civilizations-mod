package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public record TracksBeside(List<TrackWork> work, Joined overOldBridges, Optional<String> obstacle) {
	public static final String TIGHT_CURVE = "a tight curve";
	public static final String OTHER_LINE = "a different line";
	private static final double CURVE_STEP = 4;
	private static final double CURVE_SLACK = 2;
	private static final double LAND_STEP = 1;
	private static final double BEFORE_A_BRIDGE = 2;

	public interface Buildings {
		Optional<String> at(int x, int z);
	}

	public record OldTracks(int number, Joints joints) {
		private boolean haveNarrowBridges() {
			return number == 1 || !joints.isEmpty();
		}
	}

	public static TracksBeside of(RailSpline first, int side, List<BridgeSpan> bridges, int mostTracks,
		TerrainProbe probe, Buildings buildings, LineCrossings lines) {
		List<TrackWork> work = new ArrayList<>(List.of(TrackWork.of(first, RailEdge.FIRST_TRACK, side, bridges, probe)));
		for (int track = 1; track < mostTracks; track++) {
			RailSpline beside = first.beside(track * side * RailEdge.TRACK_GAP);
			Optional<String> obstacle = lines.areCrossedSafely(beside, List.of(0.0)) ? obstacle(first, beside, buildings)
				: Optional.of(OTHER_LINE);
			if (obstacle.isPresent()) {
				return new TracksBeside(List.copyOf(work), Joined.NONE, obstacle);
			}
			work.add(TrackWork.of(first, track, side, bridges, probe));
		}
		return new TracksBeside(List.copyOf(work), Joined.NONE, Optional.empty());
	}

	public TracksBeside upgrade(RailSpline first, int side, List<BridgeSpan> bridges, TerrainProbe probe, OldTracks old) {
		if (work.size() <= old.number) {
			return this;
		}
		int oldLanes = old.joints.lanes(old.number);
		TrackWork missing = work.get(old.number);
		for (int lane = 1; lane < oldLanes; lane++) {
			TrackWork whole = lane < old.number ? work.get(lane) : TrackWork.NONE;
			missing = missing.plus(whole).minus(TrackWork.of(first, lane, side, bridges, probe, old.joints, oldLanes));
		}
		List<TrackWork> toDo = new ArrayList<>(work);
		toDo.set(old.number, missing);
		return new TracksBeside(List.copyOf(toDo),
			old.haveNarrowBridges() ? overOldBridges(first, side, bridges, probe) : Joined.NONE, obstacle);
	}

	private Joined overOldBridges(RailSpline first, int side, List<BridgeSpan> bridges, TerrainProbe probe) {
		int lanes = work.size();
		double before = Joints.ramp(lanes) + BEFORE_A_BRIDGE;
		List<Range> ranges = new ArrayList<>();
		for (BridgeSpan span : bridges) {
			Range range = new Range(span.sStart(), span.sEnd()).grown(before);
			if (!ranges.isEmpty() && ranges.getLast().overlaps(range)) {
				range = new Range(ranges.removeLast().start(), range.end());
			}
			ranges.add(range);
		}
		Joints joints = new Joints(ranges);
		boolean isAtAGate = ranges.stream().anyMatch(range -> range.start() <= 0 || range.end() >= first.length());
		if (ranges.isEmpty() || isAtAGate || IntStream.range(1, lanes)
				.anyMatch(track -> isTight(joints.track(first, track * side * RailEdge.TRACK_GAP, lanes)))) {
			return Joined.NONE;
		}
		return new Joined(joints, IntStream.range(0, lanes)
			.mapToObj(track -> TrackWork.of(first, track, side, bridges, probe, joints, lanes)).toList());
	}

	private static Optional<String> obstacle(RailSpline first, RailSpline beside, Buildings buildings) {
		if (isTight(first) || isTight(beside)) {
			return Optional.of(TIGHT_CURVE);
		}
		for (double s = 0; s <= beside.length(); s += LAND_STEP) {
			Optional<String> building = building(beside, s, buildings);
			if (building.isPresent()) {
				return building;
			}
		}
		return Optional.empty();
	}

	static Optional<String> building(RailSpline track, double s, Buildings buildings) {
		Vec3d centre = track.sampleAt(s);
		Vec3d edge = track.right(s).scale(RailColumns.HALF_WIDTH);
		return List.of(centre.subtract(edge), centre, centre.add(edge)).stream()
			.flatMap(at -> buildings.at((int) Math.floor(at.x()), (int) Math.floor(at.z())).stream()).findFirst();
	}

	private static boolean isTight(RailSpline spline) {
		return StationGeometry.minRadius(spline, CURVE_STEP) < LineBrief.MIN_RADIUS_SIDE_BY_SIDE - CURVE_SLACK;
	}
}
