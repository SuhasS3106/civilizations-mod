package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

public record DockFront(Vec3d middle, Vec3d outward, double halfWidth) {
	public static final double FIRST_BERTH = 5;
	public static final double BERTH_SPACE = 9;
	private static final double WATER_BETWEEN = 2;
	private static final int BERTHS = 2;
	private static final double STEP = 5;

	public static DockFront of(Set<Pos> footprint, int rotation) {
		int minX = footprint.stream().mapToInt(Pos::x).min().orElse(0);
		int maxX = footprint.stream().mapToInt(Pos::x).max().orElse(0) + 1;
		int minZ = footprint.stream().mapToInt(Pos::z).min().orElse(0);
		int maxZ = footprint.stream().mapToInt(Pos::z).max().orElse(0) + 1;
		Vec3d outward = outward(rotation);
		double sizeX = maxX - minX;
		double sizeZ = maxZ - minZ;
		double halfDepth = (outward.x() != 0 ? sizeX : sizeZ) / 2;
		double halfWidth = (outward.x() != 0 ? sizeZ : sizeX) / 2;
		Vec3d centre = new Vec3d((minX + maxX) / 2.0, 0, (minZ + maxZ) / 2.0);
		return new DockFront(centre.add(outward.scale(halfDepth)), outward, halfWidth);
	}

	private static Vec3d outward(int rotation) {
		return switch (Math.floorMod(rotation, 4)) {
			case 1 -> new Vec3d(1, 0, 0);
			case 2 -> new Vec3d(0, 0, 1);
			case 3 -> new Vec3d(-1, 0, 0);
			default -> new Vec3d(0, 0, -1);
		};
	}

	public CraftMotion berth(int index, double y) {
		return berth(Collections.nCopies(index, 0.0), 0, y);
	}

	public CraftMotion berth(List<Double> widthsBefore, double width, double y) {
		double before = widthsBefore.stream().mapToDouble(other -> Math.max(BERTH_SPACE, other + WATER_BETWEEN)).sum();
		Vec3d place = middle.add(outward.scale(before + Math.max(FIRST_BERTH, width / 2 + WATER_BETWEEN / 2)));
		double yaw = Heading.wrap(Formations.yaw(Vec3d.ZERO, outward) + 90);
		return CraftMotion.at(new Vec3d(place.x(), y, place.z()), yaw);
	}

	public List<Vec3d> soundings() {
		Vec3d along = new Vec3d(-outward.z(), 0, outward.x());
		return DoubleStream.iterate(1, out -> out <= FIRST_BERTH + BERTHS * BERTH_SPACE, out -> out + STEP).boxed()
			.flatMap(out -> Stream.of(-1.0, -0.5, 0.0, 0.5, 1.0)
				.map(side -> middle.add(outward.scale(out)).add(along.scale(side * (halfWidth - 1)))))
			.toList();
	}
}
