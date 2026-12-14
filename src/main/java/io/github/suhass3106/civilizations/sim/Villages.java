package io.github.suhass3106.civilizations.sim;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class Villages {
	private Villages() {
	}

	public static Optional<Village> byId(CivWorldState state, int id) {
		return state.villages.stream().filter(v -> v.id == id).findFirst();
	}

	public static Optional<Village> nearest(CivWorldState state, Pos pos) {
		return state.villages.stream().min(byDistance(pos));
	}

	public static Optional<Village> containing(CivWorldState state, Pos pos, int unclaimedRadius) {
		return state.villages.stream()
			.filter(v -> v.centre.horizontalDistance(pos) <= radius(v, unclaimedRadius))
			.min(byDistance(pos));
	}

	public static Optional<Village> ruledBy(CivWorldState state, PlayerRef player) {
		return allRuledBy(state, player).findFirst();
	}

	public static Optional<Village> ruledBy(CivWorldState state, PlayerRef player, Pos near) {
		return allRuledBy(state, player).min(byDistance(near));
	}

	public static Stream<Village> allRuledBy(CivWorldState state, PlayerRef player) {
		return state.kingdoms.stream()
			.filter(k -> k.rulers.contains(player))
			.flatMap(k -> k.villageIds.stream())
			.map(id -> byId(state, id))
			.flatMap(Optional::stream);
	}

	public static Village discover(CivWorldState state, Pos bell, long seed, int discoveryRadius) {
		Optional<Village> existing = state.villages.stream().filter(v -> bell.equals(v.centre)).findFirst();
		if (existing.isPresent()) {
			return existing.get();
		}
		Optional<Village> moved = state.villages.stream()
			.filter(v -> v.status != Village.Status.RULED && v.centre.horizontalDistance(bell) <= discoveryRadius)
			.min(byDistance(bell));
		if (moved.isPresent()) {
			moved.get().centre = bell;
			return moved.get();
		}
		int id = state.villages.stream().mapToInt(v -> v.id).max().orElse(0) + 1;
		Village village = new Village(id, "Village " + id, bell, seed);
		state.villages.add(village);
		return village;
	}

	private static double radius(Village village, int unclaimedRadius) {
		return village.status == Village.Status.RULED ? village.buildRadius : unclaimedRadius;
	}

	private static Comparator<Village> byDistance(Pos pos) {
		return Comparator.<Village>comparingDouble(v -> v.centre.horizontalDistance(pos))
			.thenComparingInt(v -> v.id);
	}
}
