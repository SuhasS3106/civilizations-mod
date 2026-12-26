package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.OptionalDouble;

public record SampledGround(WorldSampler sampler) implements AirDrop.Ground {
	@Override
	public OptionalDouble dry(double x, double z) {
		int blockX = (int) Math.floor(x);
		int blockZ = (int) Math.floor(z);
		Land land = sampler.land(blockX, blockZ);
		int height = sampler.naturalY(blockX, blockZ);
		boolean isWet = height < sampler.seaLevel() || land == Land.OCEAN || land == Land.RIVER;
		return isWet ? OptionalDouble.empty() : OptionalDouble.of(height + 1);
	}
}
