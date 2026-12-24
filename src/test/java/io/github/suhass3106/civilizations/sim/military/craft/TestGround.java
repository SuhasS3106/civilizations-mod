package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.function.BiPredicate;
import java.util.function.DoubleBinaryOperator;

record TestGround(DoubleBinaryOperator heights, DoubleBinaryOperator depths, BiPredicate<Integer, Integer> chunks)
		implements MotionGround {
	static TestGround flat() {
		return heights((x, z) -> 0);
	}

	static TestGround heights(DoubleBinaryOperator heights) {
		return new TestGround(heights, (x, z) -> 0, (x, z) -> true);
	}

	static TestGround depths(DoubleBinaryOperator depths) {
		return new TestGround((x, z) -> 0, depths, (x, z) -> true);
	}

	TestGround readyWhere(BiPredicate<Integer, Integer> ready) {
		return new TestGround(heights, depths, ready);
	}

	@Override
	public double height(double x, double z) {
		return heights.applyAsDouble(x, z);
	}

	@Override
	public double waterDepth(double x, double z) {
		return depths.applyAsDouble(x, z);
	}

	@Override
	public boolean ready(int chunkX, int chunkZ) {
		return chunks.test(chunkX, chunkZ);
	}
}
