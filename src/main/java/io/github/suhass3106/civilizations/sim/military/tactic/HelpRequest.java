package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.OptionalInt;

public record HelpRequest(int id, int squadId, Vec3d place, Target target, long tick, OptionalInt answeredBy) {
	public enum Target {
		SOLDIERS,
		CRAFT,
		STRUCTURE,
		AIRCRAFT,
		SHIP,
		OBSTACLE;

		public boolean isACraft() {
			return this == CRAFT || this == AIRCRAFT || this == SHIP;
		}

		public boolean isBuilt() {
			return this == STRUCTURE || this == OBSTACLE;
		}
	}

	HelpRequest answered(int helperId) {
		return new HelpRequest(id, squadId, place, target, tick, OptionalInt.of(helperId));
	}

	HelpRequest open() {
		return new HelpRequest(id, squadId, place, target, tick, OptionalInt.empty());
	}

	public boolean isOpen() {
		return answeredBy.isEmpty();
	}
}
