package io.github.suhass3106.civilizations.sim.world;

import java.util.function.IntBinaryOperator;

final class FakeSampler implements WorldSampler {
	interface LandAt {
		Land at(int x, int z);
	}

	private LandAt land = (x, z) -> Land.FARMLAND;
	private IntBinaryOperator height = (x, z) -> 70;

	FakeSampler land(LandAt value) {
		land = value;
		return this;
	}

	FakeSampler height(IntBinaryOperator value) {
		height = value;
		return this;
	}

	@Override
	public Land land(int x, int z) {
		return land.at(x, z);
	}

	@Override
	public String biome(int x, int z) {
		return "minecraft:plains";
	}

	@Override
	public int naturalY(int x, int z) {
		return height.applyAsInt(x, z);
	}

	@Override
	public int seaLevel() {
		return 63;
	}
}
