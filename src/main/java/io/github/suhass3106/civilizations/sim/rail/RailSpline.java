package io.github.suhass3106.civilizations.sim.rail;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;

public final class RailSpline {
	public static final int SAMPLES_PER_SEGMENT = 32;
	private static final int PIECES_BESIDE = 4;
	private static final double SHORTEST_PIECE = 1e-3;
	private static final double SLOPE_STEP = 0.01;
	private static final Vec3d FALLBACK_TANGENT = new Vec3d(1, 0, 0);

	private final List<CubicBezier3D> segments;
	private final double[] cumulative;

	public RailSpline(List<CubicBezier3D> segments) {
		if (segments.isEmpty()) {
			throw new IllegalArgumentException("A spline needs at least one segment");
		}
		this.segments = List.copyOf(segments);
		this.cumulative = new double[segments.size() * SAMPLES_PER_SEGMENT + 1];
		Vec3d previous = segments.get(0).p0();
		for (int k = 1; k < cumulative.length; k++) {
			Vec3d point = pointAtSample(k);
			cumulative[k] = cumulative[k - 1] + point.subtract(previous).length();
			previous = point;
		}
	}

	public List<CubicBezier3D> segments() {
		return segments;
	}

	public double length() {
		return cumulative[cumulative.length - 1];
	}

	public RailSpline reversed() {
		return new RailSpline(segments.reversed().stream().map(CubicBezier3D::reversed).toList());
	}

	public List<CubicBezier3D> after(double s) {
		Location at = locate(s);
		List<CubicBezier3D> rest = new ArrayList<>(segments.subList(at.segment, segments.size()));
		rest.set(0, rest.getFirst().after(at.t));
		return rest;
	}

	public double endOf(int segment) {
		return cumulative[(segment + 1) * SAMPLES_PER_SEGMENT];
	}

	public Vec3d sampleAt(double s) {
		Location at = locate(s);
		return segments.get(at.segment).point(at.t);
	}

	public Vec3d tangentAt(double s) {
		Location at = locate(s);
		Vec3d derivative = segments.get(at.segment).derivative(at.t);
		if (derivative.length() > 1e-12) {
			return derivative.normalize();
		}
		return nearestNonZeroTangent(at.segment * SAMPLES_PER_SEGMENT + (int) Math.round(at.t * SAMPLES_PER_SEGMENT));
	}

	public Vec3d right(double s) {
		return right(tangentAt(s));
	}

	private static Vec3d right(Vec3d tangent) {
		Vec3d flat = tangent.flat().normalize();
		return flat.length() == 0 ? new Vec3d(0, 0, 1) : flat.cross(Vec3d.UP);
	}

	public RailSpline beside(double right) {
		return beside(s -> right, List.of());
	}

	public RailSpline beside(DoubleUnaryOperator right, List<Double> cuts) {
		List<CubicBezier3D> pieces = new ArrayList<>();
		for (int segment = 0; segment < segments.size(); segment++) {
			List<Double> ends = pieceEnds(segment, cuts);
			for (int piece = 1; piece < ends.size(); piece++) {
				pieces.add(beside(segment, ends.get(piece - 1), ends.get(piece), right));
			}
		}
		return new RailSpline(pieces);
	}

	private List<Double> pieceEnds(int segment, List<Double> cuts) {
		TreeSet<Double> ends = new TreeSet<>();
		IntStream.rangeClosed(0, PIECES_BESIDE).forEach(piece -> ends.add((double) piece / PIECES_BESIDE));
		cuts.stream().map(this::locate).filter(at -> at.segment == segment).map(Location::t)
			.filter(t -> ends.stream().noneMatch(end -> Math.abs(end - t) < SHORTEST_PIECE)).forEach(ends::add);
		return List.copyOf(ends);
	}

	private double distanceAt(int segment, double t) {
		double sample = segment * SAMPLES_PER_SEGMENT + t * SAMPLES_PER_SEGMENT;
		int before = Math.min((int) sample, cumulative.length - 2);
		return cumulative[before] + (sample - before) * (cumulative[before + 1] - cumulative[before]);
	}

	private CubicBezier3D beside(int segment, double from, double to, DoubleUnaryOperator right) {
		CubicBezier3D whole = segments.get(segment);
		CubicBezier3D piece = (from == 0 ? whole : whole.after(from)).splitAt((to - from) / (1 - from));
		double startS = distanceAt(segment, from);
		double endS = distanceAt(segment, to);
		Vec3d rightAtStart = right(piece.derivative(0));
		Vec3d rightAtEnd = right(piece.derivative(1));
		Vec3d start = piece.p0().add(rightAtStart.scale(right.applyAsDouble(startS)));
		Vec3d end = piece.p3().add(rightAtEnd.scale(right.applyAsDouble(endS)));
		double share = start.horizontalDistance(end) / piece.p0().horizontalDistance(piece.p3());
		Vec3d first = piece.p1().subtract(piece.p0());
		Vec3d last = piece.p2().subtract(piece.p3());
		return new CubicBezier3D(start,
			start.add(stretched(first, share)).add(rightAtStart.scale(slope(right, startS) * first.horizontalLength())),
			end.add(stretched(last, share)).add(rightAtEnd.scale(-slope(right, endS) * last.horizontalLength())), end);
	}

	private double slope(DoubleUnaryOperator right, double s) {
		double before = Math.max(0, s - SLOPE_STEP);
		double after = Math.min(length(), s + SLOPE_STEP);
		return (right.applyAsDouble(after) - right.applyAsDouble(before)) / (after - before);
	}

	private static Vec3d stretched(Vec3d handle, double share) {
		return new Vec3d(handle.x() * share, handle.y(), handle.z() * share);
	}

	public double distanceNear(Vec3d place) {
		double best = 0;
		double nearest = Double.MAX_VALUE;
		Vec3d from = segments.getFirst().p0();
		for (int k = 1; k < cumulative.length; k++) {
			Vec3d to = pointAtSample(k);
			Vec3d chord = to.subtract(from);
			double square = chord.dot(chord);
			double share = square == 0 ? 0 : Math.clamp(place.subtract(from).dot(chord) / square, 0, 1);
			double away = from.lerp(to, share).subtract(place).length();
			if (away < nearest) {
				nearest = away;
				best = cumulative[k - 1] + share * (cumulative[k] - cumulative[k - 1]);
			}
			from = to;
		}
		return best;
	}

	public record Location(int segment, double t) {
	}

	private Vec3d pointAtSample(int k) {
		Location at = locationOfSample(k, 0);
		return segments.get(at.segment).point(at.t);
	}

	private Location locationOfSample(int k, double fraction) {
		int segment = Math.min(k / SAMPLES_PER_SEGMENT, segments.size() - 1);
		double local = k - segment * SAMPLES_PER_SEGMENT + fraction;
		return new Location(segment, local / SAMPLES_PER_SEGMENT);
	}

	public Location locate(double s) {
		double clamped = Math.max(0, Math.min(length(), s));
		int low = 0;
		int high = cumulative.length - 2;
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (cumulative[mid] <= clamped) {
				low = mid;
			} else {
				high = mid - 1;
			}
		}
		double span = cumulative[low + 1] - cumulative[low];
		double fraction = span > 0 ? Math.min(1, (clamped - cumulative[low]) / span) : 0;
		return locationOfSample(low, fraction);
	}

	private Vec3d nearestNonZeroTangent(int sample) {
		for (int offset = 0; offset < cumulative.length; offset++) {
			for (int k : new int[] {sample - offset, sample + offset}) {
				if (k >= 0 && k < cumulative.length) {
					Location at = locationOfSample(k, 0);
					Vec3d derivative = segments.get(at.segment).derivative(at.t);
					if (derivative.length() > 1e-12) {
						return derivative.normalize();
					}
				}
			}
		}
		return FALLBACK_TANGENT;
	}
}
