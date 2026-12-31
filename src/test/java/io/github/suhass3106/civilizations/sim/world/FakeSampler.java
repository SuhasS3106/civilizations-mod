package io.github.suhass3106.civilizations.sim.world;

import java.util.function.IntBinaryOperator;

public final class FakeSampler implements WorldSampler {
	public interface LandAt {
		Land at(int x, int z);
	}

	public interface BiomeAt {
		String at(int x, int z);
	}

	private LandAt land = (x, z) -> Land.FARMLAND;
	private BiomeAt biome = (x, z) -> "minecraft:plains";
	private IntBinaryOperator height = (x, z) -> 70;
	private IntBinaryOperator rough = (x, z) -> height.applyAsInt(x, z);

	public FakeSampler land(LandAt value) {
		land = value;
		return this;
	}

	public FakeSampler biome(BiomeAt value) {
		biome = value;
		return this;
	}

	FakeSampler height(IntBinaryOperator value) {
		height = value;
		return this;
	}

	FakeSampler rough(IntBinaryOperator value) {
		rough = value;
		return this;
	}

	@Override
	public int roughY(int x, int z) {
		return rough.applyAsInt(x, z);
	}

	@Override
	public Land land(int x, int z) {
		return land.at(x, z);
	}

	@Override
	public String biome(int x, int z) {
		return biome.at(x, z);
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
