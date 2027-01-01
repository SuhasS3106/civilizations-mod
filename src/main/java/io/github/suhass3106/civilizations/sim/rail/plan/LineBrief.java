package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import java.util.List;
import java.util.Set;
import java.util.function.LongPredicate;
import java.util.stream.IntStream;

public record LineBrief(JunctionSpec from, JunctionSpec to, TerrainProbe probe, Set<Long> closed,
	int cantileverMinLength, int tracks, int side, LineCrossings lines, LongPredicate foreign) {
	public static final double MIN_RADIUS = 24;
	public static final double MIN_RADIUS_SIDE_BY_SIDE = 48;
	private static final double CURVE_SLACK = 1;

	public LineBrief(JunctionSpec from, JunctionSpec to, TerrainProbe probe, Set<Long> closed, int cantileverMinLength,
			int tracks, int side, LineCrossings lines) {
		this(from, to, probe, closed, cantileverMinLength, tracks, side, lines, chunk -> false);
	}

	public LineBrief over(LongPredicate foreignLand) {
		return new LineBrief(from, to, probe, closed, cantileverMinLength, tracks, side, lines, foreignLand);
	}

	LineBrief withTracks(int number) {
		return new LineBrief(from, to, probe, closed, cantileverMinLength, number, side, lines, foreign);
	}

	boolean isClosed(long chunk) {
		return closed.contains(chunk) || foreign.test(chunk);
	}

	public boolean isStillSafe(FitResult fit, LineCrossings linesNow) {
		return linesNow.areCrossedSafely(new RailSpline(fit.segments()), withTracks(fit.work().size()).tracksToTheRight());
	}

	public double minRadius() {
		return tracks == 1 ? MIN_RADIUS : MIN_RADIUS_SIDE_BY_SIDE;
	}

	double tightestCurve() {
		return minRadius() + widthBetweenOuterTracks() + CURVE_SLACK;
	}

	double widthBetweenOuterTracks() {
		return (tracks - 1) * RailEdge.TRACK_GAP;
	}

	double cutFromACorner() {
		return cutFromACorner(tightestCurve(), Math.PI / 4);
	}

	static double cutFromACorner(double radius, double turn) {
		return radius * Math.tan(Math.abs(turn) / 2);
	}

	List<Double> tracksToTheRight() {
		return IntStream.range(0, tracks).mapToObj(track -> track * side * RailEdge.TRACK_GAP).toList();
	}

	double climb() {
		return Math.abs(to.position().y() - from.position().y());
	}

	double distance() {
		return from.position().horizontalDistance(to.position());
	}
}
