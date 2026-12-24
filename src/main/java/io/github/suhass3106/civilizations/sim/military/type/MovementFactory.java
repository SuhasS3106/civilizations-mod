package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.craft.Movement;

@FunctionalInterface
public interface MovementFactory {
	Movement forLength(double length);
}
