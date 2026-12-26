package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayList;
import java.util.Comparator;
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
	private static final double[] ARCH_RADII = {30, 40, 64};
	private static final int ARCH_STEP_DEGREES = 5;
	private static final int MAX_ARCH_FITS = 3;
	private static final int MAX_ARCH_TRIES = 24;

	private LineSurvey() {
	}

	private record Line(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		Set<Long> closed, SearchLimits limits, int cantileverMinLength, NodeBudget budget) {
		FitOutcome attempt(int runOut) {
			return fit(RouteSearch.find(probe, start, startOut, end, endOut, closed, limits, runOut, budget));
		}

		FitOutcome attemptSmooth(int runOut) {
			return fitSmooth(RouteSearch.find(probe, start, startOut, end, endOut, closed, limits, runOut, budget));
		}

		FitOutcome attemptArch(List<Waypoint> path) {
			FitOutcome first = RailSplineFitter.attempt(start, startOut, end, endOut, path, probe, closed,
				cantileverMinLength);
			return first instanceof FitOutcome.Fitted ? first
				: RailSplineFitter.attemptSmooth(start, startOut, end, endOut, path, probe, closed, cantileverMinLength);
		}

		boolean clear(List<Waypoint> path) {
			return path.stream().noneMatch(w -> probe.ocean(w.x(), w.z())
				|| closed.contains(new ChunkKey(w.x() >> 4, w.z() >> 4).packed()));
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

		private FitOutcome fitSmooth(SearchResult result) {
			return switch (result) {
				case SearchResult.NotFound notFound -> new FitOutcome.Unfit(FailureKind.OTHER, notFound.reason(),
					List.of());
				case SearchResult.Found found -> RailSplineFitter.attemptSmooth(start, startOut, end, endOut, found.path(),
					probe, closed, cantileverMinLength);
			};
		}
	}

	public static FitOutcome survey(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end,
		CardinalDir endOut, Set<Long> closed, SearchLimits limits, int cantileverMinLength) {
		return survey(probe, start, startOut, end, endOut, closed, limits, cantileverMinLength,
			fit -> fit.length() + fit.earthwork() + fit.bridgeLength() + fit.cantileverLength());
	}

	public record Survey(FitOutcome outcome, String how) {
	}

	public static FitOutcome survey(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end,
		CardinalDir endOut, Set<Long> closed, SearchLimits limits, int cantileverMinLength,
		ToDoubleFunction<FitResult> cost) {
		return explain(probe, start, startOut, end, endOut, closed, limits, cantileverMinLength, cost).outcome();
	}

	public static Survey explain(TerrainProbe probe, Vec3d start, CardinalDir startOut, Vec3d end,
		CardinalDir endOut, Set<Long> closed, SearchLimits limits, int cantileverMinLength,
		ToDoubleFunction<FitResult> cost) {
		Line line = new Line(probe, start, startOut, end, endOut, closed, limits, cantileverMinLength,
			new NodeBudget((long) BUDGET_FACTOR * limits.maxNodes()));
		FitOutcome outcome = line.attempt(1);
		if (outcome instanceof FitOutcome.Fitted) {
			return new Survey(outcome, "first try");
		}
		int bestRunOut = 1;
		if (kind(outcome) == FailureKind.CURVE_TOO_TIGHT) {
			for (int runOut : LONGER_RUN_OUTS) {
				FitOutcome longer = line.attempt(runOut);
				if (longer instanceof FitOutcome.Fitted) {
					return new Survey(longer, "straight run-out of " + runOut + " cells at each station");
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
			if (kind(outcome) == FailureKind.CURVE_TOO_TIGHT) {
				for (int runOut : new int[] {1, 2, 3}) {
					FitOutcome smooth = line.attemptSmooth(runOut);
					if (smooth instanceof FitOutcome.Fitted) {
						return new Survey(smooth, "chord-scaled curves with run-out of " + runOut + " cells");
					}
				}
			}
		}
		if (kind(outcome) == FailureKind.TOO_STEEP) {
			double needed = RailSplineFitter.trackToClimb(Math.abs(end.y() - start.y())) * CLIMB_MARGIN;
			FitResult arch = bestArch(line, needed, cost);
			if (arch != null) {
				return new Survey(new FitOutcome.Fitted(arch), "arch to one side");
			}
			FitResult detour = bestDetour(line, bestRunOut, cost, needed);
			if (detour != null) {
				return new Survey(new FitOutcome.Fitted(detour), "detour through a via point");
			}
			return new Survey(outcome, "first try; no arch or detour fits");
		}
		if (kind(outcome) == FailureKind.CROSSES_ROAD) {
			FitResult detour = bestDetour(line, bestRunOut, cost, Math.hypot(end.x() - start.x(), end.z() - start.z()));
			if (detour != null) {
				return new Survey(new FitOutcome.Fitted(detour), "detour to a better road crossing");
			}
		}
		return new Survey(outcome, "first try");
	}

	private static FitResult bestDetour(Line line, int runOut, ToDoubleFunction<FitResult> cost, double needed) {
		FitResult best = null;
		for (int[] via : candidates(line.start(), line.end(), needed)) {
			if (line.attemptVia(via, runOut) instanceof FitOutcome.Fitted fitted
				&& (best == null || cost.applyAsDouble(fitted.fit()) < cost.applyAsDouble(best))) {
				best = fitted.fit();
			}
		}
		return best;
	}

	private record Arch(double turn, double radius, int side, double length) {
	}

	private static FitResult bestArch(Line line, double needed, ToDoubleFunction<FitResult> cost) {
		Vec3d a = line.start().add(line.startOut().vector().scale(RailSplineFitter.LEAD_OUT));
		Vec3d b = line.end().add(line.endOut().vector().scale(RailSplineFitter.LEAD_OUT));
		List<Arch> arches = arches(Math.hypot(b.x() - a.x(), b.z() - a.z()), needed, line.limits().maxLength());
		FitResult best = null;
		int fits = 0;
		int tries = 0;
		for (Arch arch : arches) {
			if (fits >= MAX_ARCH_FITS || tries >= MAX_ARCH_TRIES) {
				break;
			}
			List<Waypoint> path = ArchPath.between(line.probe(), a, b, arch.turn(), arch.radius(), arch.side())
				.filter(line::clear).orElse(null);
			if (path == null) {
				continue;
			}
			tries++;
			if (line.attemptArch(path) instanceof FitOutcome.Fitted fitted) {
				fits++;
				if (best == null || cost.applyAsDouble(fitted.fit()) < cost.applyAsDouble(best)) {
					best = fitted.fit();
				}
			}
		}
		return best;
	}

	static List<Arch> arches(double distance, double needed, double maxLength) {
		List<Arch> result = new ArrayList<>();
		for (double radius : ARCH_RADII) {
			for (int degrees = ARCH_STEP_DEGREES; degrees < 180; degrees += ARCH_STEP_DEGREES) {
				double turn = Math.toRadians(degrees);
				double length = ArchPath.length(distance, turn, radius);
				boolean closes = length >= 4 * radius * turn;
				if (Double.isFinite(length) && closes && length >= needed && length <= maxLength) {
					result.add(new Arch(turn, radius, 1, length));
					result.add(new Arch(turn, radius, -1, length));
				}
			}
		}
		result.sort(Comparator.comparingDouble(Arch::length));
		return result;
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
