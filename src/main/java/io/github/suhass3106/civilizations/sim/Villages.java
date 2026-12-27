package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class Villages {
	private static final int LARGEST_BUILDING = 256;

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
			.filter(v -> v.centre.horizontalDistance(pos) <= v.buildRadius)
			.min(byDistance(pos));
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
