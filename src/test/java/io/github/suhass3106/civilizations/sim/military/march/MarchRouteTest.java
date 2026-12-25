package io.github.suhass3106.civilizations.sim.military.march;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.march.MarchCosts.Cell;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;

class MarchRouteTest {
	private static final Vec3d FROM = new Vec3d(8, 71, 8);
	private static final Vec3d TO = new Vec3d(648, 71, 8);
	private static final MarchCosts NO_ROADS = new MarchCosts(Set.of());

	private static WorldSampler world(BiFunction<Integer, Integer, Land> land) {
		return new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				return land.apply(x, z);
			}

			@Override
			public String biome(int x, int z) {
				return "minecraft:plains";
			}

			@Override
			public int roughY(int x, int z) {
				return 70;
			}

			@Override
			public int naturalY(int x, int z) {
				return 70;
			}

			@Override
			public int seaLevel() {
				return 63;
			}
		};
	}

	private static double time(March march) {
		double time = 0;
		Vec3d from = march.start();
		for (March.Leg leg : march.legs()) {
			time += leg.to().subtract(from).horizontalLength() / leg.speed();
			from = leg.to();
		}
		return time;
	}

	@Test
	void routePrefersARoad() {
		Set<Cell> road = new HashSet<>();
		for (int x = 0; x <= 40; x++) {
			road.add(new Cell(x, 4));
		}
		March march = MarchRoute.find(world((x, z) -> Land.FARMLAND), new MarchCosts(road), FROM, TO).orElseThrow();
		assertTrue(march.legs().stream().filter(leg -> leg.speed() == MarchCosts.ROAD).count() > 25);
	}

	@Test
	void routeGoesAroundASea() {
		WorldSampler world = world((x, z) -> x > 200 && x < 300 && Math.abs(z) < 200 ? Land.OCEAN : Land.FARMLAND);
		March march = MarchRoute.find(world, NO_ROADS, FROM, TO).orElseThrow();
		assertTrue(march.legs().stream().noneMatch(leg -> world.land((int) leg.to().x(), (int) leg.to().z()) == Land.OCEAN));
		assertTrue(march.length() > 700);
	}

	@Test
	void seaWithoutAnEndHasNoRoute() {
		WorldSampler world = world((x, z) -> x > 200 && x < 300 ? Land.OCEAN : Land.FARMLAND);
		assertTrue(MarchRoute.find(world, NO_ROADS, FROM, TO).isEmpty());
	}

	@Test
	void forestIsSlower() {
		March open = MarchRoute.find(world((x, z) -> Land.FARMLAND), NO_ROADS, FROM, TO).orElseThrow();
		March forest = MarchRoute.find(world((x, z) -> Land.FOREST), NO_ROADS, FROM, TO).orElseThrow();
		assertTrue(time(forest) > time(open) * 1.2);
	}

	@Test
	void oneWalkEqualsManyWalks() {
		March start = new March(FROM, java.util.List.of(new March.Leg(new Vec3d(108, 70, 8), 0.5),
			new March.Leg(new Vec3d(308, 70, 8), 1)), 0);
		March many = start;
		for (int i = 0; i < 100; i++) {
			many = many.walk(3);
		}
		assertEquals(start.walk(300).done(), many.done(), 1e-6);
		assertEquals(200, many.done(), 1e-6);
	}

	@Test
	void marchEndsAtItsTarget() {
		March march = March.straight(FROM, TO, 1).walk(10_000);
		assertTrue(march.arrived());
		assertEquals(TO, march.place(march.done()));
	}
}
