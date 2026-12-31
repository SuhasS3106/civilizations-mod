package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ColumnCase;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.DoubleStream;

public final class JunctionPlaces {
	private static final int MOST = 3;
	private static final double STEP = 20;
	private static final double APART = 100;
	private static final double SWITCH = 40;
	private static final double SAMPLE = 4;
	private static final double STEEPEST = 0.005;
	private static final double STRAIGHT = 0.9999;

	public record Place(double s, JunctionSpec end) {
	}

	private JunctionPlaces() {
	}

	public static List<Place> of(RailEdge line, Vec3d from, boolean towardTheStart, TerrainProbe probe) {
		RailSpline track = line.spline();
		List<Place> places = new ArrayList<>();
		DoubleStream.iterate(SWITCH, s -> s <= track.length() - SWITCH, s -> s + STEP)
			.filter(s -> isPermitted(line, s, probe)).boxed()
			.sorted(Comparator.comparingDouble(s -> track.sampleAt(s).horizontalDistance(from)
				+ (towardTheStart ? s : track.length() - s) / 2))
			.filter(s -> places.size() < MOST && places.stream().allMatch(known -> Math.abs(known.s - s) >= APART))
			.forEach(s -> places.add(new Place(s, end(track, s, towardTheStart))));
		return places;
	}

	private static JunctionSpec end(RailSpline track, double s, boolean towardTheStart) {
		CardinalDir way = CardinalDir.nearest(track.tangentAt(s));
		return new JunctionSpec(track.sampleAt(s), towardTheStart ? way : way.opposite());
	}

	private static boolean isPermitted(RailEdge line, double middle, TerrainProbe probe) {
		RailSpline track = line.spline();
		Range around = new Range(middle - SWITCH, middle + SWITCH);
		Vec3d along = CardinalDir.nearest(track.tangentAt(middle)).vector();
		return line.bridges.stream().noneMatch(span -> around.overlaps(new Range(span.sStart(), span.sEnd())))
			&& DoubleStream.iterate(around.start(), s -> s <= around.end(), s -> s + SAMPLE).allMatch(s -> {
				Vec3d way = track.tangentAt(s);
				Vec3d at = track.sampleAt(s);
				int x = (int) Math.floor(at.x());
				int z = (int) Math.floor(at.z());
				ColumnCase kind = RailColumns.kind(probe.groundY(x, z) - at.y(), probe.river(x, z),
					RailColumns.bankHeight(false));
				return way.flat().normalize().dot(along) >= STRAIGHT
					&& Math.abs(way.y()) <= STEEPEST * way.horizontalLength()
					&& kind != ColumnCase.BRIDGE && kind != ColumnCase.TUNNEL;
			});
	}

	public static List<CubicBezier3D> sharedTrack(RailEdge line, Place place, boolean towardTheStart) {
		RailSpline track = line.spline();
		return towardTheStart ? track.reversed().after(track.length() - place.s) : track.after(place.s);
	}
}
