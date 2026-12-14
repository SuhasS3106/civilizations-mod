package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class BridgeRuns {
	public static final double BRIDGE_DEPTH = 4;
	public static final int MARGIN = BridgeSpan.HALF_WIDTH + 1;
	public static final double MIN_STRETCH = 4;
	public static final double JOIN_GAP = 2;
	public static final double MERGE_DISTANCE = 32;
	public static final double DROP_DISTANCE = 2 * RailSplineFitter.MIN_RADIUS;
	private static final int MAX_WALK = 512;

	private BridgeRuns() {
	}

	public record Stretch(double sStart, double sEnd) {
	}

	public record LockedRun(CardinalDir axis, int crossCoord, Vec3d start, Vec3d end, double startS, double endS,
		double flatY) {
		public double length() {
			return Math.hypot(end.x() - start.x(), end.z() - start.z());
		}
	}

	public static List<Stretch> stretches(RailSpline spline, TerrainProbe probe) {
		List<Stretch> result = new ArrayList<>();
		double first = -1;
		double last = -1;
		for (double s = RailSplineFitter.LEAD_OUT; s <= spline.length() - RailSplineFitter.LEAD_OUT; s += 1) {
			Vec3d p = spline.sampleAt(s);
			int x = (int) Math.floor(p.x());
			int z = (int) Math.floor(p.z());
			if (probe.groundY(x, z) - p.y() >= -BRIDGE_DEPTH && !probe.river(x, z)) {
				continue;
			}
			if (first >= 0 && s - last > JOIN_GAP) {
				addIfLong(result, first, last + 1);
				first = -1;
			}
			if (first < 0) {
				first = s;
			}
			last = s;
		}
		if (first >= 0) {
			addIfLong(result, first, last + 1);
		}
		return result;
	}

	private static void addIfLong(List<Stretch> result, double sStart, double sEnd) {
		if (sEnd - sStart >= MIN_STRETCH) {
			result.add(new Stretch(sStart, sEnd));
		}
	}

	public static Optional<LockedRun> align(Stretch stretch, RailSpline spline, TerrainProbe probe,
		Set<Long> closedCells, CardinalDir startOut, CardinalDir endOut) {
		CardinalDir axis = nearestAxis(spline.sampleAt(stretch.sEnd()).subtract(spline.sampleAt(stretch.sStart())));
		Vec3d m = spline.sampleAt((stretch.sStart() + stretch.sEnd()) / 2);
		boolean alongX = axis.dx() != 0;
		int cross = (int) Math.floor(alongX ? m.z() : m.x());
		int middle = (int) Math.floor(alongX ? m.x() : m.z());
		int lo = middle;
		while (middle - lo < MAX_WALK && isBridge(probe, alongX, lo - 1, cross, m.y())) {
			lo--;
		}
		int hi = middle;
		while (hi - middle < MAX_WALK && isBridge(probe, alongX, hi + 1, cross, m.y())) {
			hi++;
		}
		lo -= MARGIN;
		hi += MARGIN;
		for (int a = lo; a <= hi; a++) {
			int x = alongX ? a : cross;
			int z = alongX ? cross : a;
			if (closedCells.contains(ChunkKey.ofBlock(x, z).packed())) {
				return Optional.empty();
			}
		}
		boolean forward = axis.dx() + axis.dz() > 0;
		Vec3d startFlat = blockCentre(alongX, forward ? lo : hi, cross);
		Vec3d endFlat = blockCentre(alongX, forward ? hi : lo, cross);
		double startS = nearestS(spline, startFlat, 1);
		double endS = nearestS(spline, endFlat, 1);
		double length = spline.length();
		double lead = RailSplineFitter.LEAD_OUT;
		double turn = lead + RailSplineFitter.MIN_RADIUS;
		if (startS < lead || endS > length - lead || endS <= startS) {
			return Optional.empty();
		}
		if (startS < turn && axis != startOut || endS > length - turn && axis != endOut.opposite()) {
			return Optional.empty();
		}
		Vec3d start = withY(startFlat, Math.round(spline.sampleAt(startS).y()));
		Vec3d end = withY(endFlat, Math.round(spline.sampleAt(endS).y()));
		return Optional.of(new LockedRun(axis, cross, start, end, startS, endS, flatY(start, end)));
	}

	public static List<LockedRun> resolve(List<LockedRun> runs) {
		List<LockedRun> list = new ArrayList<>(runs);
		list.sort(Comparator.comparingDouble(LockedRun::startS));
		boolean changed = true;
		while (changed) {
			changed = false;
			for (int i = 0; i + 1 < list.size(); i++) {
				LockedRun prev = list.get(i);
				LockedRun next = list.get(i + 1);
				double gap = next.startS() - prev.endS();
				if (prev.axis() == next.axis() && prev.crossCoord() == next.crossCoord() && gap <= MERGE_DISTANCE) {
					list.set(i, new LockedRun(prev.axis(), prev.crossCoord(), prev.start(), next.end(), prev.startS(),
						next.endS(), flatY(prev.start(), next.end())));
					list.remove(i + 1);
					changed = true;
					break;
				}
				if (gap < DROP_DISTANCE) {
					list.remove(prev.length() < next.length() ? i : i + 1);
					changed = true;
					break;
				}
			}
		}
		return list;
	}

	public static double nearestS(RailSpline spline, Vec3d target, double step) {
		double best = 0;
		double bestDistance = Double.MAX_VALUE;
		for (double s = 0; s <= spline.length(); s += step) {
			Vec3d p = spline.sampleAt(s);
			double distance = Math.hypot(p.x() - target.x(), p.z() - target.z());
			if (distance < bestDistance) {
				bestDistance = distance;
				best = s;
			}
		}
		return best;
	}

	private static CardinalDir nearestAxis(Vec3d v) {
		CardinalDir best = CardinalDir.EAST;
		for (CardinalDir dir : CardinalDir.values()) {
			if (dir.vector().dot(v) > best.vector().dot(v)) {
				best = dir;
			}
		}
		return best;
	}

	private static boolean isBridge(TerrainProbe probe, boolean alongX, int a, int cross, double trackY) {
		int x = alongX ? a : cross;
		int z = alongX ? cross : a;
		return probe.river(x, z) || probe.groundY(x, z) < trackY - BRIDGE_DEPTH;
	}

	private static Vec3d blockCentre(boolean alongX, int a, int cross) {
		return alongX ? new Vec3d(a + 0.5, 0, cross + 0.5) : new Vec3d(cross + 0.5, 0, a + 0.5);
	}

	private static Vec3d withY(Vec3d p, double y) {
		return new Vec3d(p.x(), y, p.z());
	}

	private static double flatY(Vec3d start, Vec3d end) {
		return Math.round((start.y() + end.y()) / 2);
	}
}
