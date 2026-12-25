package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public record Tactic(long startTick, Map<Integer, Part> parts) {
	public record Part(String group, int step, long sinceTick, Vec3d start) {
		Part next(long tick) {
			return new Part(group, step + 1, tick, start);
		}
	}

	public Tactic {
		parts = Collections.unmodifiableMap(new TreeMap<>(parts));
	}

	Tactic with(Map<Integer, Part> newParts) {
		return new Tactic(startTick, newParts);
	}
}
