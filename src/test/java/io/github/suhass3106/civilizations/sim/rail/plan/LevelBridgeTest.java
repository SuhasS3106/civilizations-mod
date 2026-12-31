package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LevelBridgeTest {
	private static final int LANDS = 200;
	private static final int DRY_IN_FRONT = 64;
	private static final int DRY_ASIDE = 20;
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);

	static JunctionSpec station(TerrainProbe land, int x, int z, CardinalDir outward) {
		int dryX = IntStream.iterate(x, next -> next + 8).filter(next -> isDryInFront(land, next, z, outward)).findFirst()
			.orElseThrow();
		return new JunctionSpec(new Vec3d(dryX + 0.5, land.groundY(dryX, z), z + 0.5), outward);
	}

	private static boolean isDryInFront(TerrainProbe land, int x, int z, CardinalDir outward) {
		return IntStream.rangeClosed(-DRY_ASIDE, DRY_ASIDE).allMatch(aside -> IntStream.range(0, DRY_IN_FRONT)
			.noneMatch(ahead -> land.river(x + outward.dx() * ahead + outward.dz() * aside,
				z + outward.dz() * ahead + outward.dx() * aside)));
	}

	private static RailSpline onTheMap(RailSpline track) {
		return new RailSpline(track.segments().stream().map(curve -> new CubicBezier3D(flat(curve.p0()), flat(curve.p1()),
			flat(curve.p2()), flat(curve.p3()))).toList());
	}

	private static Vec3d flat(Vec3d point) {
		return new Vec3d(point.x(), 0, point.z());
	}

	static LineBrief brief(long seed) {
		Random random = new Random(seed);
		RandomLand land = new RandomLand(seed);
		int distance = 300 + random.nextInt(900);
		int across = random.nextInt(distance) - distance / 2;
		JunctionSpec from = station(land, 0, 0, CardinalDir.EAST);
		JunctionSpec to = station(land, distance, across, CardinalDir.values()[random.nextInt(4)]);
		return new LineBrief(from, to, land, Set.of(), 16, 1 + (int) (seed % 5), random.nextBoolean() ? 1 : -1,
			LineCrossings.NONE);
	}

	private static void assertEachBridgeIsStraightAndLevel(String line, LineBrief brief, FitResult fit) {
		RailSpline first = new RailSpline(fit.segments());
		for (double across : brief.tracksToTheRight()) {
			double radius = StationGeometry.minRadius(onTheMap(across == 0 ? first : first.beside(across)), 0.5);
			assertTrue(radius >= brief.minRadius(), line + " has a radius of " + radius + " on the track at " + across);
		}
		for (BridgeSpan span : fit.bridges()) {
			Vec3d start = first.sampleAt(span.sStart());
			for (double s = span.sStart(); s <= span.sEnd(); s += 1) {
				Vec3d at = first.sampleAt(s);
				assertEquals(start.y(), at.y(), 0.02, line + " slopes at " + s);
				assertEquals(span.crossCoord() + 0.5, span.axis().dx() != 0 ? at.z() : at.x(), 0.02, line + " bends at " + s);
			}
		}
		int withoutASpan = 0;
		for (double s = RailSplineFitter.LEAD_OUT; s < first.length() - RailSplineFitter.LEAD_OUT; s += 1) {
			double at = s;
			boolean isOnASpan = fit.bridges().stream().anyMatch(span -> span.sStart() - 2 <= at && at <= span.sEnd() + 2);
			boolean needsABridge = brief.tracksToTheRight().stream().anyMatch(across -> needsABridge(first, at, across, brief));
			withoutASpan = needsABridge && !isOnASpan ? withoutASpan + 1 : 0;
			assertTrue(withoutASpan <= BridgeRuns.MIN_STRETCH, line + " has a bridge without a span at " + s);
		}
	}

	private static boolean needsABridge(RailSpline first, double s, double across, LineBrief brief) {
		Vec3d track = first.sampleAt(s).add(first.right(s).scale(across));
		int x = (int) Math.floor(track.x());
		int z = (int) Math.floor(track.z());
		return brief.probe().river(x, z) || track.y() - brief.probe().groundY(x, z) > RailColumns.HIGHEST_BANK;
	}

	@Test
	void eachBridgeOnRandomLandIsStraightAndLevel() {
		Map<String, Integer> results = new TreeMap<>();
		for (long seed = 0; seed < LANDS; seed++) {
			LineBrief brief = brief(seed);
			LineSurvey.Survey survey = LineSurvey.explain(brief, LIMITS, FitResult::length);
			String line = "land " + seed + " with " + brief.tracks() + " tracks";
			switch (survey.outcome()) {
				case FitOutcome.Fitted fitted -> {
					results.merge((fitted.fit().bridges().isEmpty() ? "no bridge" : "bridge") + ", " + survey.how(), 1,
						Integer::sum);
					assertEachBridgeIsStraightAndLevel(line, brief, fitted.fit());
				}
				case FitOutcome.Unfit unfit -> results.merge("UNFIT " + (brief.tracks() == 1 ? "single " : "wide ")
					+ unfit.kind() + " " + unfit.reason().split(":")[0], 1, Integer::sum);
			}
		}
		int unfit = results.entrySet().stream().filter(entry -> entry.getKey().startsWith("UNFIT"))
			.mapToInt(Map.Entry::getValue).sum();
		assertTrue(unfit <= LANDS / 5, results.toString());
	}
}
