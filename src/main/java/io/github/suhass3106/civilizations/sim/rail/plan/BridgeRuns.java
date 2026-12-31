package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;

public final class BridgeRuns {
	public static final int MARGIN = BridgeSpan.HALF_WIDTH + 1;
	public static final double MIN_STRETCH = 4;
	public static final double JOIN_GAP = 2;
	public static final double MERGE_DISTANCE = 32;
	private static final double LEAST_GAP = 1;
	private static final double COVER_SLACK = 1.5;
	private static final int MAX_WALK = 512;

	private BridgeRuns() {
	}

	record Stretch(double startS, double endS, double depth) {
	}

	record LockedRun(CardinalDir axis, int crossCoord, Vec3d start, Vec3d end, double startS, double endS,
		double lowestY, double highestY) {
		boolean isBridge() {
			return axis != null;
		}

		double flatY() {
			return start.y();
		}

		boolean covers(Stretch stretch) {
			return isBridge() && startS - COVER_SLACK <= stretch.startS() && stretch.endS() <= endS + COVER_SLACK;
		}

		private boolean isJustBefore(LockedRun next) {
			return axis == next.axis && crossCoord == next.crossCoord
				&& next.startS - endS <= (isBridge() ? MERGE_DISTANCE : LEAST_GAP);
		}

		private LockedRun joinedWith(LockedRun next) {
			double lowest = Math.max(lowestY, next.lowestY);
			double highest = Math.min(highestY, next.highestY);
			double wanted = endS - startS >= next.endS - next.startS ? flatY() : next.flatY();
			double y = Math.max(lowest, Math.min(highest, wanted));
			Vec3d last = next.endS > endS ? next.end : end;
			return new LockedRun(axis, crossCoord, new Vec3d(start.x(), y, start.z()), new Vec3d(last.x(), y, last.z()),
				startS, Math.max(endS, next.endS), lowest, highest);
		}
	}

	static boolean areApart(List<LockedRun> runs) {
		return IntStream.range(1, runs.size()).allMatch(k -> runs.get(k).startS() - runs.get(k - 1).endS() >= LEAST_GAP);
	}

	static List<Stretch> stretches(TrackLine line, LineBrief brief, int bankHeight) {
		List<Stretch> result = new ArrayList<>();
		double first = -1;
		double last = -1;
		double deepest = 0;
		for (double s = RailSplineFitter.LEAD_OUT; s <= line.plan().length() - RailSplineFitter.LEAD_OUT; s += 1) {
			double depth = depth(line.at(s), line.right(s), brief);
			if (depth <= bankHeight) {
				continue;
			}
			if (first >= 0 && s - last > JOIN_GAP) {
				addIfLong(result, first, last + 1, deepest);
				first = -1;
			}
			if (first < 0) {
				first = s;
				deepest = 0;
			}
			deepest = Math.max(deepest, depth);
			last = s;
		}
		if (first >= 0) {
			addIfLong(result, first, last + 1, deepest);
		}
		return result;
	}

	private static double depth(Vec3d first, Vec3d right, LineBrief brief) {
		return brief.tracksToTheRight().stream().mapToDouble(across -> depth(first.add(right.scale(across)), brief.probe()))
			.max().orElseThrow();
	}

	private static double depth(Vec3d track, TerrainProbe probe) {
		int x = (int) Math.floor(track.x());
		int z = (int) Math.floor(track.z());
		return probe.river(x, z) ? Double.POSITIVE_INFINITY : track.y() - probe.groundY(x, z);
	}

	private static void addIfLong(List<Stretch> result, double startS, double endS, double depth) {
		if (endS - startS >= MIN_STRETCH) {
			result.add(new Stretch(startS, endS, depth));
		}
	}

	private record Axis(CardinalDir dir, int cross, LineBrief brief, int bankHeight) {
		Vec3d at(int along, double y) {
			return dir.dx() != 0 ? new Vec3d(along + 0.5, y, cross + 0.5) : new Vec3d(cross + 0.5, y, along + 0.5);
		}

		int along(Vec3d place) {
			return (int) Math.floor(dir.dx() != 0 ? place.x() : place.z());
		}

		boolean isBridge(int along, double y) {
			return depth(at(along, y), dir.rotate(1).vector(), brief) > bankHeight;
		}

		private List<Vec3d> tracks(int along) {
			Vec3d right = dir.rotate(1).vector();
			return brief.tracksToTheRight().stream().map(across -> at(along, 0).add(right.scale(across))).toList();
		}

		boolean isClosed(int along) {
			return tracks(along).stream().anyMatch(track -> brief.closed()
				.contains(ChunkKey.ofBlock((int) Math.floor(track.x()), (int) Math.floor(track.z())).packed()));
		}

		double highestGround(int from, int to) {
			double highest = Double.NEGATIVE_INFINITY;
			for (int along = from; along <= to; along++) {
				for (Vec3d track : tracks(along)) {
					highest = Math.max(highest,
						brief.probe().groundY((int) Math.floor(track.x()), (int) Math.floor(track.z())));
				}
			}
			return highest;
		}
	}

	static Optional<LockedRun> align(Stretch stretch, TrackLine line, LineBrief brief, int bankHeight) {
		double middleS = (stretch.startS() + stretch.endS()) / 2;
		TrackPlan.Piece piece = line.plan().pieceAt(middleS);
		Vec3d middle = line.at(middleS);
		return axis(piece, middle, brief, bankHeight)
			.flatMap(axis -> align(middle, piece, line.plan().length(), axis));
	}

	private static Optional<Axis> axis(TrackPlan.Piece piece, Vec3d middle, LineBrief brief, int bankHeight) {
		return piece.axis().map(dir ->
			new Axis(dir, (int) Math.floor(dir.dx() != 0 ? middle.z() : middle.x()), brief, bankHeight));
	}

	static Optional<LockedRun> over(TrackPlan plan, double startS, double endS, LineBrief brief, double lowestY) {
		TrackPlan.Piece piece = plan.pieceAt((startS + endS) / 2);
		Vec3d start = piece.at(startS);
		Vec3d end = piece.at(endS);
		return axis(piece, start, brief, RailColumns.BANK_HEIGHT).flatMap(axis -> {
			int one = axis.along(start);
			int other = axis.along(end);
			return run(piece, plan.length(), axis, Math.min(one, other), Math.max(one, other), lowestY, lowestY);
		});
	}

	private static Optional<LockedRun> align(Vec3d middle, TrackPlan.Piece piece, double length, Axis axis) {
		int from = axis.along(middle);
		int lo = from;
		while (from - lo < MAX_WALK && axis.isBridge(lo - 1, middle.y())) {
			lo--;
		}
		int hi = from;
		while (hi - from < MAX_WALK && axis.isBridge(hi + 1, middle.y())) {
			hi++;
		}
		return run(piece, length, axis, lo, hi, axis.highestGround(lo, hi), middle.y());
	}

	private static Optional<LockedRun> run(TrackPlan.Piece piece, double length, Axis axis, int from, int to,
		double lowestY, double wantedY) {
		CardinalDir dir = axis.dir();
		int lo = from - MARGIN;
		int hi = to + MARGIN;
		for (int a = lo; a <= hi; a++) {
			if (axis.isClosed(a)) {
				return Optional.empty();
			}
		}
		boolean forward = dir.dx() + dir.dz() > 0;
		Vec3d start = axis.at(forward ? lo : hi, 0);
		Vec3d end = axis.at(forward ? hi : lo, 0);
		double startS = piece.startS() + start.subtract(piece.from()).dot(dir.vector());
		double endS = piece.startS() + end.subtract(piece.from()).dot(dir.vector());
		if (startS < Math.max(piece.startS(), RailSplineFitter.LEAD_OUT)
			|| endS > Math.min(piece.endS(), length - RailSplineFitter.LEAD_OUT)) {
			return Optional.empty();
		}
		double y = Math.max(lowestY, Math.round(wantedY));
		return Optional.of(new LockedRun(dir, axis.cross(), start.add(Vec3d.UP.scale(y)), end.add(Vec3d.UP.scale(y)),
			startS, endS, lowestY, Double.POSITIVE_INFINITY));
	}

	static List<LockedRun> joined(List<LockedRun> runs) {
		List<LockedRun> result = new ArrayList<>();
		for (LockedRun run : runs.stream().sorted(Comparator.comparingDouble(LockedRun::startS)).toList()) {
			if (!result.isEmpty() && result.getLast().isJustBefore(run)) {
				result.add(result.removeLast().joinedWith(run));
			} else {
				result.add(run);
			}
		}
		return result;
	}

	static Optional<double[]> levels(double from, double[] wanted, double[] lowest, double[] highest,
		double[] distances, double to, DoubleUnaryOperator mostClimb) {
		int n = wanted.length;
		double[] low = new double[n];
		double[] high = new double[n];
		double lowAfter = to;
		double highAfter = to;
		for (int k = n - 1; k >= 0; k--) {
			double climb = mostClimb.applyAsDouble(distances[k + 1]);
			low[k] = Math.max(lowest[k], Math.ceil(lowAfter - climb));
			high[k] = Math.min(highest[k], Math.floor(highAfter + climb));
			if (low[k] > high[k]) {
				return Optional.empty();
			}
			lowAfter = low[k];
			highAfter = high[k];
		}
		double[] levels = new double[n];
		double before = from;
		for (int k = 0; k < n; k++) {
			double climb = mostClimb.applyAsDouble(distances[k]);
			double least = Math.max(low[k], Math.ceil(before - climb));
			double most = Math.min(high[k], Math.floor(before + climb));
			if (least > most) {
				return Optional.empty();
			}
			levels[k] = Math.clamp(wanted[k], least, most);
			before = levels[k];
		}
		return n == 0 && Math.abs(to - from) > mostClimb.applyAsDouble(distances[0]) ? Optional.empty()
			: Optional.of(levels);
	}

	public static double nearestS(RailSpline spline, Vec3d target, double step) {
		double best = 0;
		double bestDistance = Double.MAX_VALUE;
		for (double s = 0; s <= spline.length(); s += step) {
			double distance = spline.sampleAt(s).horizontalDistance(target);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = s;
			}
		}
		return best;
	}
}
