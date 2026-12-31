package io.github.suhass3106.civilizations.sim.rail;

import java.util.List;
import java.util.stream.IntStream;

public final class RailSpline {
	public static final int SAMPLES_PER_SEGMENT = 32;
	private static final int PIECES_BESIDE = 4;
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
		Vec3d flat = new Vec3d(tangent.x(), 0, tangent.z()).normalize();
		return flat.length() == 0 ? new Vec3d(0, 0, 1) : flat.cross(Vec3d.UP);
	}

	public RailSpline beside(double right) {
		return new RailSpline(segments.stream().flatMap(segment -> IntStream.range(0, PIECES_BESIDE)
			.mapToObj(piece -> beside(piece(segment, piece), right))).toList());
	}

	private static CubicBezier3D piece(CubicBezier3D segment, int piece) {
		CubicBezier3D rest = piece == 0 ? segment : segment.after((double) piece / PIECES_BESIDE);
		return rest.splitAt(1.0 / (PIECES_BESIDE - piece));
	}

	private static CubicBezier3D beside(CubicBezier3D piece, double right) {
		Vec3d start = piece.p0().add(right(piece.derivative(0)).scale(right));
		Vec3d end = piece.p3().add(right(piece.derivative(1)).scale(right));
		double share = start.horizontalDistance(end) / piece.p0().horizontalDistance(piece.p3());
		return new CubicBezier3D(start, start.add(stretched(piece.p1().subtract(piece.p0()), share)),
			end.add(stretched(piece.p2().subtract(piece.p3()), share)), end);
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
