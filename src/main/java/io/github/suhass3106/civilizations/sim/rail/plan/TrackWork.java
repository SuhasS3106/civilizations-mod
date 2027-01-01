package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ColumnCase;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.List;

public record TrackWork(double length, double earthwork, double bridgeLength, double cantileverLength) {
	public static final TrackWork NONE = new TrackWork(0, 0, 0, 0);
	private static final double EARTHWORK_MIN = 1;
	private static final double SHARE_OF_A_WIDER_BRIDGE = RailEdge.TRACK_GAP / (2 * BridgeSpan.HALF_WIDTH + 1);

	public TrackWork plus(TrackWork other) {
		return new TrackWork(length + other.length, earthwork + other.earthwork, bridgeLength + other.bridgeLength,
			cantileverLength + other.cantileverLength);
	}

	public static TrackWork sum(List<TrackWork> tracks) {
		return tracks.stream().reduce(NONE, TrackWork::plus);
	}

	public TrackWork onlyBridges() {
		return new TrackWork(0, 0, bridgeLength, cantileverLength);
	}

	public TrackWork withoutBridges() {
		return new TrackWork(length, earthwork, 0, 0);
	}

	TrackWork minus(TrackWork other) {
		return new TrackWork(length - other.length, earthwork - other.earthwork, bridgeLength - other.bridgeLength,
			cantileverLength - other.cantileverLength);
	}

	static TrackWork of(RailSpline first, int track, int side, List<BridgeSpan> spans, TerrainProbe probe) {
		return of(first, track, side, spans, probe, Joints.NONE, track + 1);
	}

	static TrackWork of(RailSpline first, int track, int side, List<BridgeSpan> spans, TerrainProbe probe,
			Joints joints, int lanes) {
		boolean isFirst = track == RailEdge.FIRST_TRACK;
		RailSpline spline = isFirst ? first : joints.track(first, track * side * RailEdge.TRACK_GAP, lanes);
		double share = isFirst ? 1 : SHARE_OF_A_WIDER_BRIDGE;
		double earthwork = 0;
		double bridge = 0;
		double joined = 0;
		for (double s = 0; s <= spline.length(); s += 1) {
			if (!isFirst && joints.apart(s * first.length() / spline.length(), first.length(), lanes) == 0) {
				joined += 1;
				continue;
			}
			Vec3d p = spline.sampleAt(s);
			int x = (int) Math.floor(p.x());
			int z = (int) Math.floor(p.z());
			double gap = probe.groundY(x, z) - p.y();
			if (Math.abs(gap) > EARTHWORK_MIN) {
				earthwork += Math.abs(gap);
			}
			double at = s * first.length() / spline.length();
			boolean isOnASpan = spans.stream().anyMatch(span -> span.contains(at));
			if (RailColumns.kind(gap, probe.river(x, z), RailColumns.bankHeight(isOnASpan)) == ColumnCase.BRIDGE) {
				bridge += share;
			}
		}
		double cantilever = spans.stream().filter(span -> span.style() == BridgeStyle.CANTILEVER)
			.filter(span -> isFirst || joints.apart(span.sStart(), first.length(), lanes) > 0)
			.mapToDouble(BridgeSpan::length).sum();
		return new TrackWork(Math.max(0, spline.length() - joined), earthwork, bridge, cantilever * share);
	}
}
