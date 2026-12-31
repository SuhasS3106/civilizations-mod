package io.github.suhass3106.civilizations.sim.kingdom;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

record LongestBorder(String seat, int sides) {
	static Optional<LongestBorder> of(Map<String, Integer> sidesBySeat, Seats seats) {
		Map<Realm, Integer> sidesByRealm = new HashMap<>();
		sidesBySeat.forEach((seat, sides) -> sidesByRealm.merge(seats.realmOf(seat), sides, Integer::sum));
		return longest(sidesByRealm, Realm::key).flatMap(realm -> {
			Map<String, Integer> own = new HashMap<>(sidesBySeat);
			own.keySet().removeIf(seat -> !seats.realmOf(seat).equals(realm));
			return longest(own, Function.identity())
				.map(seat -> new LongestBorder(seat, sidesByRealm.get(realm)));
		});
	}

	private static <K> Optional<K> longest(Map<K, Integer> sides, Function<K, String> name) {
		return sides.keySet().stream()
			.min(Comparator.<K>comparingInt(key -> -sides.get(key)).thenComparing(name));
	}
}
