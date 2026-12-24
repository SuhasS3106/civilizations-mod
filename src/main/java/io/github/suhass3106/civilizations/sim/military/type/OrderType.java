package io.github.suhass3106.civilizations.sim.military.type;

import java.util.Set;

public record OrderType(String id, String kind, Set<TargetKind> targets) {
	public OrderType {
		targets = Set.copyOf(targets);
	}
}
