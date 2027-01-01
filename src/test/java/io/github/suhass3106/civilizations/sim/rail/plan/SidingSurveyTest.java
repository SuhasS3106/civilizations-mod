package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingSurvey.Land;
import io.github.suhass3106.civilizations.sim.rail.plan.SidingSurvey.Start;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SidingSurveyTest {
	private static final Set<Pos> CAMP = box(75, 45, 86, 56);
	private static final TracksBeside.Buildings ONLY_THE_CAMP =
		(x, z) -> CAMP.contains(new Pos(x, 0, z)) ? Optional.of("camp") : Optional.empty();

	private static Set<Pos> box(int minX, int minZ, int maxX, int maxZ) {
		return IntStream.rangeClosed(minX, maxX).boxed()
			.flatMap(x -> IntStream.rangeClosed(minZ, maxZ).mapToObj(z -> new Pos(x, 0, z))).collect(Collectors.toSet());
	}

	private static List<Template> platforms() {
		return Stream.of(CardinalDir.values()).map(out -> {
			boolean turned = out.dx() != 0;
			Set<Pos> footprint = box(0, 0, turned ? 7 : 23, turned ? 23 : 7);
			return new Template("platform", Map.of(), footprint, new Pos(0, 0, 0), Optional.empty());
		}).toList();
	}

	private static Optional<SidingPlan> survey(TerrainProbe probe, TracksBeside.Buildings buildings) {
		RailNode gate = new RailNode(1, new Vec3d(0.5, 64, 0.5), CardinalDir.EAST, 1, 1);
		return SidingSurvey.cheapest(List.of(new Start(gate, 0)), CAMP, platforms(),
			new Land(probe, buildings, LineCrossings.NONE), RailSettings.defaults(), fit -> fit.total().length());
	}

	@Test
	void aSidingGoesFromTheGateToAPlatformBesideTheCamp() {
		SidingPlan plan = survey(FakeTerrain.flat(), ONLY_THE_CAMP).orElseThrow();
		RailSpline track = new RailSpline(plan.fit().segments());
		assertEquals(0, track.sampleAt(0).subtract(new Vec3d(0.5, 64, 0.5)).length(), 1e-6);
		assertEquals(0, track.sampleAt(track.length()).subtract(plan.end().position()).length(), 1e-3);
		assertTrue(track.length() <= RailSettings.defaults().maxSidingLength(), "length " + track.length());
		assertTrue(plan.land().stream().noneMatch(CAMP::contains));
		assertEquals(63, plan.platform().y());
	}

	@Test
	void aBuildingOnTheShortestWayGivesADifferentWay() {
		Pos platform = survey(FakeTerrain.flat(), ONLY_THE_CAMP).orElseThrow().platform();
		Set<Pos> house = box(platform.x(), platform.z(), platform.x() + 3, platform.z() + 3);
		TracksBeside.Buildings both = (x, z) -> house.contains(new Pos(x, 0, z)) ? Optional.of("house")
			: ONLY_THE_CAMP.at(x, z);
		SidingPlan plan = survey(FakeTerrain.flat(), both).orElseThrow();
		assertTrue(plan.land().stream().noneMatch(house::contains));
	}

	@Test
	void waterAroundTheCampPermitsNoSiding() {
		assertEquals(Optional.empty(), survey(FakeTerrain.withOcean((x, z) -> x > 50), ONLY_THE_CAMP));
	}

	@Test
	void aBuildingInFrontOfTheGatePermitsNoSiding() {
		assertEquals(Optional.empty(), survey(FakeTerrain.flat(), (x, z) -> x == 10 ? Optional.of("wall") : Optional.empty()));
	}
}
