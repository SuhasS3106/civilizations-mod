package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public record Tactic(long startTick, Map<Integer, Part> parts, double chance, Optional<PlanProgress> progress) {
	public static final double OF_A_PLAYER = -1;

	public record Part(String group, int step, long sinceTick, Vec3d start) {
		Part next(long tick) {
			return new Part(group, step + 1, tick, start);
		}
	}

	public Tactic {
		parts = Collections.unmodifiableMap(new TreeMap<>(parts));
	}

	public Tactic(long startTick, Map<Integer, Part> parts) {
		this(startTick, parts, OF_A_PLAYER, Optional.empty());
	}

	public boolean hasFailed() {
		return progress.filter(PlanProgress::failed).isPresent();
	}

	Tactic with(PlanProgress now) {
		return new Tactic(startTick, parts, chance, Optional.of(now));
	}

	public boolean isOfTheCommander() {
		return chance >= 0;
	}

	Tactic with(Map<Integer, Part> newParts) {
		return new Tactic(startTick, newParts, chance, progress);
	}

	Tactic withChance(double newChance) {
		return new Tactic(startTick, parts, newChance, progress);
	}
}
