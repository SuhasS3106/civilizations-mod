package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;

@FunctionalInterface
public interface Behaviour {
	Behaviour OBEYS = squad -> squad.order;
	Behaviour HOLDS = squad -> squad.order.asHold();

	Order next(Squad squad);
}
