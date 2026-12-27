package io.github.suhass3106.civilizations.military.news;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public record WireSpan(BlockPos from, BlockPos to, boolean armsAlongX) {
	public static final int PIECES = 8;
	private static final List<Double> INSULATOR_TOPS = List.of(6.95, 8.95);
	private static final double SAG = 0.7;
	private static final double HALF_A_BLOCK = 0.5;

	public List<List<Vec3>> wires() {
		return INSULATOR_TOPS.stream().flatMap(height -> Stream.of(-1, 1).map(side -> wire(height, side))).toList();
	}

	public boolean isNear(Vec3 place, double reach) {
		return Math.min(Vec3.atCenterOf(from).distanceTo(place), Vec3.atCenterOf(to).distanceTo(place)) <= reach;
	}

	private List<Vec3> wire(double height, int side) {
		Vec3 start = insulator(from, height, side);
		Vec3 end = insulator(to, height, side);
		return IntStream.rangeClosed(0, PIECES).mapToObj(piece -> {
			double along = (double) piece / PIECES;
			return start.lerp(end, along).subtract(0, SAG * 4 * along * (1 - along), 0);
		}).toList();
	}

	private Vec3 insulator(BlockPos foot, double height, int side) {
		return new Vec3(foot.getX() + HALF_A_BLOCK + (armsAlongX ? side : 0), foot.getY() + height,
			foot.getZ() + HALF_A_BLOCK + (armsAlongX ? 0 : side));
	}
}
