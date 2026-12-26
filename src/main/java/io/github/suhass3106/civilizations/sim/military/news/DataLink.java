package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Sides;
import java.util.Set;
import java.util.stream.Collectors;

public final class DataLink {
	private DataLink() {
	}

	public static Set<Integer> shared(CivWorldState state, int kingdomId) {
		if (Radar.areas(state, kingdomId).isEmpty()) {
			return Set.of();
		}
		return state.kingdoms.stream().map(kingdom -> kingdom.id)
			.filter(id -> Sides.relation(state, kingdomId, id) == Sides.Relation.ALLY)
			.filter(id -> !Radar.areas(state, id).isEmpty())
			.collect(Collectors.toUnmodifiableSet());
	}
}
