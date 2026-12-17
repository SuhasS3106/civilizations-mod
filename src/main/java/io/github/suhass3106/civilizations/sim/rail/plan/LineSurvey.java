package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;

public final class LineSurvey {
	public static final int BUDGET_FACTOR = 4;

	private static final double CLIMB_MARGIN = 1.10;
	private static final double MIN_OFFSET = 32;
	private static final double[] OFFSET_SCALES = {1.0, 1.25, 1.5};
	private static final double[] POSITIONS = {1.0 / 2, 1.0 / 3, 2.0 / 3};
	private static final int[] LONGER_RUN_OUTS = {2, 3};

	private LineSurvey() {
	}

	private record Line(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		Set<Long> closed, SearchLimits limits, int cantileverMinLength, NodeBudget budget) {
		FitOutcome attempt(int runOut) {
			return fit(RouteSearch.find(probe, start, startOut, end, endOut, closed, limits, runOut, budget));
		}

		FitOutcome attemptVia(int[] via, int runOut) {
			return fit(RouteSearch.findVia(probe, start, startOut, via[0], via[1], end, endOut, closed, limits,
				runOut, budget));
		}

		private FitOutcome fit(SearchResult result) {
			return switch (result) {
				case SearchResult.NotFound notFound -> new FitOutcome.Unfit(FailureKind.OTHER, notFound.reason(),
					List.of());
				case SearchResult.Found found -> RailSplineFitter.attempt(start, startOut, end, endOut, found.path(),
					probe, closed, cantileverMinLength);
			};
		}
	}

	public static FitOutcome survey(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end,
		CardinalDir endOut, Set<Long> closed, SearchLimits limits, int cantileverMinLength) {
		return survey(probe, start, startOut, end, endOut, closed, limits, cantileverMinLength,
			fit -> fit.length() + fit.earthwork() + fit.bridgeLength() + fit.cantileverLength());
	}

	public static FitOutcome survey(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end,
		CardinalDir endOut, Set<Long> closed, SearchLimits limits, int cantileverMinLength,
		ToDoubleFunction<FitResult> cost) {
		Line line = new Line(probe, start, startOut, end, endOut, closed, limits, cantileverMinLength,
			new NodeBudget((long) BUDGET_FACTOR * limits.maxNodes()));
		FitOutcome outcome = line.attempt(1);
		if (outcome instanceof FitOutcome.Fitted) {
			return outcome;
		}
		int bestRunOut = 1;
		if (kind(outcome) == FailureKind.CURVE_TOO_TIGHT) {
			for (int runOut : LONGER_RUN_OUTS) {
				FitOutcome longer = line.attempt(runOut);
				if (longer instanceof FitOutcome.Fitted) {
					return longer;
				}
				if (kind(longer) == FailureKind.OTHER) {
					break;
				}
				outcome = longer;
				if (kind(longer) != FailureKind.CURVE_TOO_TIGHT) {
					bestRunOut = runOut;
					break;
				}
			}
		}
		if (kind(outcome) == FailureKind.TOO_STEEP) {
			FitResult detour = bestDetour(line, bestRunOut, cost);
			if (detour != null) {
				return new FitOutcome.Fitted(detour);
			}
		}
		return outcome;
	}

	private static FitResult bestDetour(Line line, int runOut, ToDoubleFunction<FitResult> cost) {
		double needed = RailSplineFitter.trackToClimb(Math.abs(line.end().y() - line.start().y())) * CLIMB_MARGIN;
		FitResult best = null;
		for (int[] via : candidates(line.start(), line.end(), needed)) {
			if (line.attemptVia(via, runOut) instanceof FitOutcome.Fitted fitted
				&& (best == null || cost.applyAsDouble(fitted.fit()) < cost.applyAsDouble(best))) {
				best = fitted.fit();
			}
		}
		return best;
	}

	private static FailureKind kind(FitOutcome outcome) {
		return outcome instanceof FitOutcome.Unfit unfit ? unfit.kind() : null;
	}

	public static List<int[]> candidates(Vec3d start, Vec3d end, double neededLength) {
		double dx = end.x() - start.x();
		double dz = end.z() - start.z();
		double distance = Math.hypot(dx, dz);
		double half = distance / 2;
		double halfNeeded = neededLength / 2;
		double offset = Math.max(MIN_OFFSET, Math.sqrt(Math.max(0, halfNeeded * halfNeeded - half * half)));
		double leftX = dz / distance;
		double leftZ = -dx / distance;
		List<int[]> result = new ArrayList<>();
		for (double scale : OFFSET_SCALES) {
			for (double position : POSITIONS) {
				double baseX = start.x() + dx * position;
				double baseZ = start.z() + dz * position;
				for (int side : new int[] {1, -1}) {
					result.add(new int[] {
						(int) Math.round(baseX + leftX * offset * scale * side),
						(int) Math.round(baseZ + leftZ * offset * scale * side)});
				}
			}
		}
		return result;
	}
}
