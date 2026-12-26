package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.battle.Zone;
import java.util.Set;

public record Zones(Set<Zone> from, Set<Zone> hits) {
	public Zones {
		from = Set.copyOf(from);
		hits = Set.copyOf(hits);
	}

	public boolean reach(Zone own, Zone enemy) {
		return (from.isEmpty() || from.contains(own)) && hits.contains(enemy);
	}
}
