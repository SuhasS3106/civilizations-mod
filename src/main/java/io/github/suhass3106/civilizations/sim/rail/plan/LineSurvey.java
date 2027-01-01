package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

public final class LineSurvey {
	public static final int BUDGET_FACTOR = 4;

	private static final int MOST_LESSONS = 12;
	private static final double CLIMB_MARGIN = 1.10;
	private static final double MIN_OFFSET = 32;
	private static final double[] OFFSET_SCALES = {1.0, 1.25, 1.5};
	private static final double[] POSITIONS = {1.0 / 2, 1.0 / 3, 2.0 / 3};
	private static final double[] LONGER_WAYS = {1.0, 1.1, 1.3};
	private static final double[] CLIMBS = {0.12, 0.14};

	private LineSurvey() {
	}

	private record Line(LineBrief brief, SearchLimits limits, NodeBudget budget, ToDoubleFunction<FitResult> cost) {
		FitOutcome attempt(int runOut, TrackClimb climb) {
			return learning(hard -> RouteSearch.find(brief, limits, runOut, budget, hard, climb));
		}

		FitOutcome attemptVia(int[] via, int runOut) {
			return learning(hard -> RouteSearch.findVia(brief, via[0], via[1], limits, runOut, budget, hard));
		}

		private FitOutcome learning(Function<HardPlaces, SearchResult> search) {
			HardPlaces hard = new HardPlaces();
			FitOutcome first = fit(search.apply(hard));
			FitOutcome last = first;
			for (int lesson = 0; lesson < MOST_LESSONS && last instanceof FitOutcome.Unfit unfit
				&& hard.learn(unfit.withoutABridge()); lesson++) {
				last = fit(search.apply(hard));
			}
			return last instanceof FitOutcome.Fitted ? last : first;
		}

		private FitOutcome fit(SearchResult result) {
			return switch (result) {
				case SearchResult.NotFound notFound -> new FitOutcome.Unfit(FailureKind.OTHER, notFound.reason(),
					List.of());
				case SearchResult.Found found -> RailSplineFitter.attempt(brief, found.path(), cost);
			};
		}
	}

	public record Survey(FitOutcome outcome, String how) {
	}

	public static FitOutcome survey(LineBrief brief, SearchLimits limits, ToDoubleFunction<FitResult> cost) {
		return explain(brief, limits, cost).outcome();
	}

	public static FitOutcome widest(LineBrief brief, SearchLimits limits, ToDoubleFunction<FitResult> cost) {
		FitOutcome outcome = survey(brief, limits, cost);
		for (int tracks = brief.tracks() - 1; tracks >= 1 && outcome instanceof FitOutcome.Unfit; tracks--) {
			outcome = survey(brief.withTracks(tracks), limits, cost);
		}
		return outcome;
	}

	public static Survey explain(LineBrief brief, SearchLimits limits, ToDoubleFunction<FitResult> cost) {
		Line line = new Line(brief, limits, new NodeBudget((long) BUDGET_FACTOR * limits.maxNodes()), cost);
		FitOutcome.Unfit failure = null;
		for (int runOut = RouteSearch.runOut(brief); runOut >= 1; runOut--) {
			switch (line.attempt(runOut, TrackClimb.ON_THE_GROUND)) {
				case FitOutcome.Fitted fitted -> {
					return new Survey(fitted, "straight for " + runOut + " cells at each station");
				}
				case FitOutcome.Unfit unfit ->
					failure = failure == null || failure.kind() == FailureKind.OTHER ? unfit : failure;
			}
		}
		if (failure.kind() == FailureKind.OTHER) {
			return new Survey(failure, "no way to go around");
		}
		double needed = failure.kind() == FailureKind.TOO_STEEP
			? RailSplineFitter.trackToClimb(brief.climb()) * CLIMB_MARGIN : brief.distance();
		for (double longer : LONGER_WAYS) {
			FitResult detour = bestDetour(line, cost, needed * longer);
			if (detour != null) {
				return new Survey(new FitOutcome.Fitted(detour), "detour, because of: " + failure.kind());
			}
		}
		Line climbing = new Line(brief, limits, new NodeBudget((long) BUDGET_FACTOR * limits.maxNodes()), cost);
		for (double grade : CLIMBS) {
			TrackClimb climb = new TrackClimb.WithGrade(brief.from().position().y(), brief.to().position().y(), grade);
			for (int runOut = RouteSearch.runOut(brief); runOut >= 1; runOut--) {
				if (climbing.attempt(runOut, climb) instanceof FitOutcome.Fitted fitted) {
					return new Survey(fitted, "climb of " + grade + ", because of: " + failure.kind());
				}
			}
		}
		boolean isAtACliff = failure.kind() == FailureKind.NO_BRIDGE && Cliffs.areInFrontOfAStation(brief);
		return new Survey(isAtACliff ? failure.because(Cliffs.IN_FRONT_OF_A_STATION) : failure, "no detour fits");
	}

	private static FitResult bestDetour(Line line, ToDoubleFunction<FitResult> cost, double needed) {
		FitResult best = null;
		for (int[] via : candidates(line.brief.from().position(), line.brief.to().position(), needed)) {
			for (int runOut = RouteSearch.runOut(line.brief); runOut >= 1; runOut--) {
				if (line.attemptVia(via, runOut) instanceof FitOutcome.Fitted fitted
					&& (best == null || cost.applyAsDouble(fitted.fit()) < cost.applyAsDouble(best))) {
					best = fitted.fit();
				}
			}
		}
		return best;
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
