package io.github.suhass3106.civilizations.sim.show;

import java.util.HashMap;
import java.util.Map;

public final class TownEvents {
	public enum Kind {
		TELEGRAM,
		PORTAL_MOVED
	}

	private record Key(int villageId, Kind kind) {
	}

	private final Map<Key, Integer> counts = new HashMap<>();

	public void happened(int villageId, Kind kind) {
		counts.merge(new Key(villageId, kind), 1, Integer::sum);
	}

	public int count(int villageId, Kind kind) {
		return counts.getOrDefault(new Key(villageId, kind), 0);
	}
}
