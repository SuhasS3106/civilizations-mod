package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.function.IntBinaryOperator;

public record TestSea(IntBinaryOperator ground) implements WorldSampler {
	public static final int SEA_LEVEL = 63;

	@Override
	public Land land(int x, int z) {
		return naturalY(x, z) < SEA_LEVEL ? Land.OCEAN : Land.FARMLAND;
	}

	@Override
	public String biome(int x, int z) {
		return "minecraft:ocean";
	}

	@Override
	public int naturalY(int x, int z) {
		return ground.applyAsInt(x, z);
	}

	@Override
	public int roughY(int x, int z) {
		return naturalY(x, z);
	}

	@Override
	public int seaLevel() {
		return SEA_LEVEL;
	}
}
