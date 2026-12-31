package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ColumnCase;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.IntStream;

public final class PassingPlaces {
	public static final double LONGEST_TRAIN = 160;
	private static final int LANES = 2;
	private static final double EVERY = 800;
	private static final double ROOM_AT_THE_SIGNALS = 10;
	private static final double RAMP = Joints.ramp(LANES);
	private static final double HALF = (LONGEST_TRAIN + ROOM_AT_THE_SIGNALS) / 2 + RAMP;
	private static final int SEARCH = 200;
	private static final int SEARCH_STEP = 10;
	private static final double STEP = 2;
	private static final int STEPS = (int) (2 * HALF / STEP);
	private static final double STEEPEST = 0.03;
	private static final double SMALLEST_RADIUS_OF_A_RAMP = 170;

	private final RailSpline first;
	private final RailSpline second;
	private final int side;
	private final List<BridgeSpan> bridges;
	private final TerrainProbe probe;
	private final TracksBeside.Buildings buildings;
	private final LineCrossings lines;

	private PassingPlaces(RailSpline first, int side, List<BridgeSpan> bridges, TerrainProbe probe,
			TracksBeside.Buildings buildings, LineCrossings lines) {
		this.first = first;
		this.second = first.beside(side * RailEdge.TRACK_GAP);
		this.side = side;
		this.bridges = bridges;
		this.probe = probe;
		this.buildings = buildings;
		this.lines = lines;
	}

	public static int wanted(double length) {
		return Math.max(0, (int) Math.round(length / EVERY) - 1);
	}

	public static Joined of(RailSpline first, int side, List<BridgeSpan> bridges, TerrainProbe probe,
			TracksBeside.Buildings buildings, LineCrossings lines) {
		return wanted(first.length()) == 0 ? Joined.NONE
			: new PassingPlaces(first, side, bridges, probe, buildings, lines).find();
	}

	private Joined find() {
		int wanted = wanted(first.length());
		List<Range> places = IntStream.rangeClosed(1, wanted)
			.mapToObj(place -> cheapestNear(first.length() * place / (wanted + 1))).flatMap(Optional::stream).toList();
		if (places.isEmpty()) {
			return Joined.NONE;
		}
		Joints joints = new Joints(between(places));
		return new Joined(joints,
			List.of(TrackWork.of(first, RailEdge.FIRST_TRACK + 1, side, bridges, probe, joints, LANES)));
	}

	private List<Range> between(List<Range> places) {
		List<Range> joints = new ArrayList<>();
		double from = 0;
		for (Range place : places) {
			joints.add(new Range(from, place.start() + RAMP));
			from = place.end() - RAMP;
		}
		joints.add(new Range(from, first.length()));
		return joints;
	}

	private record Candidate(Range place, long earthwork, int moved) {
	}

	private Optional<Range> cheapestNear(double middle) {
		return IntStream.rangeClosed(-SEARCH / SEARCH_STEP, SEARCH / SEARCH_STEP).map(step -> step * SEARCH_STEP).boxed()
			.flatMap(moved -> {
				Range place = new Range(middle + moved - HALF, middle + moved + HALF);
				OptionalDouble earthwork = earthwork(place);
				return earthwork.stream().mapToObj(blocks -> new Candidate(place, Math.round(blocks), Math.abs(moved)));
			})
			.min(Comparator.comparingLong(Candidate::earthwork).thenComparingInt(Candidate::moved)).map(Candidate::place);
	}

	private OptionalDouble earthwork(Range place) {
		if (bridges.stream().anyMatch(span -> place.overlaps(new Range(span.sStart(), span.sEnd())))) {
			return OptionalDouble.empty();
		}
		double blocks = 0;
		for (int step = 0; step <= STEPS; step++) {
			double s = place.start() + step * STEP;
			boolean isRamp = s < place.start() + RAMP || s > place.end() - RAMP;
			OptionalDouble here = isLevelAndWide(s, isRamp) ? earthworkAt(s) : OptionalDouble.empty();
			if (here.isEmpty()) {
				return here;
			}
			blocks += here.getAsDouble();
		}
		return OptionalDouble.of(blocks);
	}

	private boolean isLevelAndWide(double s, boolean isRamp) {
		Vec3d way = first.tangentAt(s);
		double radius = StationGeometry.radius(first.sampleAt(s - STEP), first.sampleAt(s), first.sampleAt(s + STEP));
		return Math.abs(way.y()) <= STEEPEST * way.horizontalLength()
			&& radius >= (isRamp ? SMALLEST_RADIUS_OF_A_RAMP : LineBrief.MIN_RADIUS_SIDE_BY_SIDE);
	}

	private OptionalDouble earthworkAt(double s) {
		double beside = s * second.length() / first.length();
		if (TracksBeside.building(second, beside, buildings).isPresent()) {
			return OptionalDouble.empty();
		}
		double blocks = 0;
		for (Vec3d at : List.of(first.sampleAt(s), second.sampleAt(beside))) {
			int x = (int) Math.floor(at.x());
			int z = (int) Math.floor(at.z());
			double gap = probe.groundY(x, z) - at.y();
			ColumnCase kind = RailColumns.kind(gap, probe.river(x, z), RailColumns.bankHeight(false));
			if (kind == ColumnCase.BRIDGE || kind == ColumnCase.TUNNEL || lines.areNear(at)) {
				return OptionalDouble.empty();
			}
			blocks += Math.abs(gap);
		}
		return OptionalDouble.of(blocks);
	}
}
