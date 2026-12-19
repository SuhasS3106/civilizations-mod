package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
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

	public static Optional<Village> containing(CivWorldState state, Pos pos) {
		return state.villages.stream()
			.filter(v -> v.centre.horizontalDistance(pos) <= v.buildRadius)
			.min(byDistance(pos));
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
