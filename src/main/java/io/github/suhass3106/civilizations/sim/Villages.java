package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class Villages {
	private static final int LARGEST_BUILDING = 256;
	private static final int LARGEST_WATERSIDE = 64;
	private static final int AROUND_A_FAR_BUILDING = 24;
	private static final int AROUND_A_PATH = 4;

	private Villages() {
	}

	public static Optional<Village> byId(CivWorldState state, int id) {
		return state.villages.stream().filter(v -> v.id == id).findFirst();
	}

	public static Optional<Village> nearest(CivWorldState state, Pos pos) {
		return state.villages.stream().min(byDistance(pos));
	}

	public static Optional<Village> containing(CivWorldState state, Pos pos) {
		return state.villages.stream()
			.filter(v -> isInside(v, pos.x(), pos.z(), 0))
			.min(byDistance(pos));
	}

	public static boolean isInside(Village village, double x, double z, double margin) {
		return Math.hypot(x - village.centre.x(), z - village.centre.z()) <= village.buildRadius + margin
			|| isAtAFarBuilding(village, x, z, margin) || isOnAFarPath(village, x, z, margin);
	}

	private static boolean isAtAFarBuilding(Village village, double x, double z, double margin) {
		double near = AROUND_A_FAR_BUILDING + margin;
		return Stream.concat(village.buildings.stream(), village.constructionQueue.stream().map(job -> job.target))
			.filter(building -> Math.abs(building.origin().x() - x) <= LARGEST_WATERSIDE + near
				&& Math.abs(building.origin().z() - z) <= LARGEST_WATERSIDE + near)
			.filter(building -> building.footprint().stream()
				.anyMatch(column -> column.horizontalDistance(village.centre) > village.buildRadius))
			.anyMatch(building -> building.footprint().stream()
				.anyMatch(column -> Math.abs(column.x() - x) <= near && Math.abs(column.z() - z) <= near));
	}

	private static boolean isOnAFarPath(Village village, double x, double z, double margin) {
		double near = AROUND_A_PATH + margin;
		return village.paths.stream().anyMatch(block -> Math.abs(block.x() - x) <= near && Math.abs(block.z() - z) <= near);
	}

	public static boolean hasBuildingAt(CivWorldState state, int x, int z) {
		return state.villages.stream().flatMap(village -> village.buildings.stream())
			.filter(building -> Math.abs(building.origin().x() - x) <= LARGEST_BUILDING
				&& Math.abs(building.origin().z() - z) <= LARGEST_BUILDING)
			.flatMap(building -> building.footprint().stream())
			.anyMatch(column -> column.x() == x && column.z() == z);
	}

	public static Optional<Village> ruledBy(CivWorldState state, PlayerRef player) {
		return allRuledBy(state, player).findFirst();
	}

	public static Optional<Village> ruledBy(CivWorldState state, PlayerRef player, Pos near) {
		return allRuledBy(state, player).min(byDistance(near));
	}

	public static Stream<Village> allRuledBy(CivWorldState state, PlayerRef player) {
		return Kingdoms.ruledBy(state, player).stream()
			.flatMap(k -> k.villageIds.stream())
			.map(id -> byId(state, id))
			.flatMap(Optional::stream);
	}

	private static Comparator<Village> byDistance(Pos pos) {
		return Comparator.<Village>comparingDouble(v -> v.centre.horizontalDistance(pos))
			.thenComparingInt(v -> v.id);
	}
}
