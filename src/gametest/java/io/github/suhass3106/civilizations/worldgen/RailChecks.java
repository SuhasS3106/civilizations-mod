package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.rail.NoiseTerrainProbe;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.FitOutcome;
import io.github.suhass3106.civilizations.sim.rail.plan.FitResult;
import io.github.suhass3106.civilizations.sim.rail.plan.LineBrief;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.rail.plan.LineSurvey;
import io.github.suhass3106.civilizations.sim.rail.plan.RouteSearch;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchLimits;
import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;

final class RailChecks {
	private static final int LINES = 20;
	private static final int FARTHEST = 6000;
	private static final int SHORTEST_LINE = 300;
	private static final int LONGEST_LINE = 1200;
	private static final int DRY_IN_FRONT = 64;
	private static final int DRY_ASIDE = 20;
	private static final int ASIDE_STEP = 4;
	private static final double MOST_REFUSED = 0.1;

	private RailChecks() {
	}

	static void register() {
		WorldgenCheck.register("railLinesFitTheLand", RailChecks::linesFit);
	}

	private static void linesFit(CheckContext context) {
		for (int tracks : new int[] {2, 5}) {
			linesFit(context, tracks);
		}
	}

	private static void linesFit(CheckContext context, int tracks) {
		RailSettings settings = RailSettings.defaults();
		SearchLimits limits = new SearchLimits(settings.maxSearchNodes(), settings.maxRouteLength());
		Random random = new Random(tracks);
		Map<String, Integer> results = new TreeMap<>();
		int refused = 0;
		long slowest = 0;
		for (int line = 0; line < LINES; line++) {
			TerrainProbe land = new NoiseTerrainProbe(context.level());
			LineBrief brief = brief(land, random, settings, tracks);
			long start = System.nanoTime();
			FitOutcome outcome = LineSurvey.widest(brief, limits, FitResult::length);
			slowest = Math.max(slowest, (System.nanoTime() - start) / 1_000_000);
			switch (outcome) {
				case FitOutcome.Fitted fitted -> results.merge(fitted.fit().work().size() + " tracks", 1, Integer::sum);
				case FitOutcome.Unfit unfit -> {
					refused += unfit.reason().equals(RouteSearch.NO_ROUTE) ? 0 : 1;
					results.merge(unfit.reason().split(":")[0], 1, Integer::sum);
				}
			}
		}
		String text = tracks + " tracks: " + refused + " of " + LINES + " lines refused " + results
			+ ", the slowest plan took " + slowest + " ms";
		if (refused > LINES * MOST_REFUSED) {
			context.fail(text);
		} else {
			context.note(text);
		}
	}

	private static LineBrief brief(TerrainProbe land, Random random, RailSettings settings, int tracks) {
		while (true) {
			int x = random.nextInt(-FARTHEST, FARTHEST);
			int z = random.nextInt(-FARTHEST, FARTHEST);
			double angle = random.nextDouble() * 2 * Math.PI;
			int distance = random.nextInt(SHORTEST_LINE, LONGEST_LINE);
			Optional<JunctionSpec> from = station(land, x, z, random);
			Optional<JunctionSpec> to = station(land, x + (int) (distance * Math.cos(angle)),
				z + (int) (distance * Math.sin(angle)), random);
			if (from.isPresent() && to.isPresent()) {
				return new LineBrief(from.get(), to.get(), land, Set.of(), settings.cantileverMinLength(), tracks,
					random.nextBoolean() ? 1 : -1, LineCrossings.NONE);
			}
		}
	}

	private static Optional<JunctionSpec> station(TerrainProbe land, int x, int z, Random random) {
		CardinalDir outward = CardinalDir.values()[random.nextInt(CardinalDir.values().length)];
		boolean isDry = IntStream.rangeClosed(-DRY_ASIDE / ASIDE_STEP, DRY_ASIDE / ASIDE_STEP).map(step -> step * ASIDE_STEP)
			.allMatch(aside -> IntStream.iterate(0, ahead -> ahead <= DRY_IN_FRONT, ahead -> ahead + ASIDE_STEP)
				.allMatch(ahead -> isDry(land, x + outward.dx() * ahead + outward.dz() * aside,
					z + outward.dz() * ahead + outward.dx() * aside)));
		return isDry ? Optional.of(new JunctionSpec(new Vec3d(x + 0.5, land.groundY(x, z), z + 0.5), outward))
			: Optional.empty();
	}

	private static boolean isDry(TerrainProbe land, int x, int z) {
		return !land.river(x, z) && !land.ocean(x, z);
	}
}
