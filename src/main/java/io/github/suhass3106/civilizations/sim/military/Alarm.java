package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;

public final class Alarm {
	private Alarm() {
	}

	public static boolean active(CivWorldState state, int villageId) {
		return state.military.alarms.contains(villageId);
	}

	public static boolean raise(CivWorldState state, int villageId) {
		Gates.closeAll(state, villageId);
		return state.military.alarms.add(villageId);
	}

	public static boolean end(CivWorldState state, int villageId) {
		return state.military.alarms.remove(villageId);
	}
}
