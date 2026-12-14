package io.github.suhass3106.civilizations.sim.rail.plan;

import java.util.function.BiPredicate;
import java.util.function.IntBinaryOperator;

final class FakeTerrain implements TerrainProbe {
	private final IntBinaryOperator height;
	private final BiPredicate<Integer, Integer> ocean;
	private final BiPredicate<Integer, Integer> river;

	FakeTerrain(IntBinaryOperator height, BiPredicate<Integer, Integer> ocean, BiPredicate<Integer, Integer> river) {
		this.height = height;
		this.ocean = ocean;
		this.river = river;
	}

	static FakeTerrain flat() {
		return new FakeTerrain((x, z) -> 64, (x, z) -> false, (x, z) -> false);
	}

	static FakeTerrain withOcean(BiPredicate<Integer, Integer> ocean) {
		return new FakeTerrain((x, z) -> 64, ocean, (x, z) -> false);
	}

	static FakeTerrain withHeight(IntBinaryOperator height) {
		return new FakeTerrain(height, (x, z) -> false, (x, z) -> false);
	}

	static FakeTerrain withRiver(BiPredicate<Integer, Integer> river) {
		return new FakeTerrain((x, z) -> 64, (x, z) -> false, river);
	}

	@Override
	public int groundY(int x, int z) {
		return height.applyAsInt(x, z);
	}

	@Override
	public boolean ocean(int x, int z) {
		return ocean.test(x, z);
	}

	@Override
	public boolean river(int x, int z) {
		return river.test(x, z);
	}
}
