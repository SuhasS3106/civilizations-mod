package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Map;
import java.util.Set;

public record SquadPlan(Order order, Map<SoldierId, Vec3d> places, Map<SoldierId, Integer> claims, Vec3d retreat,
		Set<SoldierId> goingBack, Morale.State morale) {
	public SquadPlan {
		places = Map.copyOf(places);
		claims = Map.copyOf(claims);
		goingBack = Set.copyOf(goingBack);
	}

	public static SquadPlan nothing(Order order, Vec3d retreat) {
		return new SquadPlan(order, Map.of(), Map.of(), retreat, Set.of(), Morale.State.STEADY);
	}

	public boolean goesBack(SoldierId soldier) {
		return goingBack.contains(soldier);
	}
}
