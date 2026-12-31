package io.github.suhass3106.civilizations.construction;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DailyLosses {
	public static final int MOST_EACH_DAY = 5;

	private record Key(UUID player, int villageId, long day) {
	}

	private final Map<Key, Integer> lost = new HashMap<>();

	public boolean record(UUID player, int villageId, long day, int loss) {
		lost.keySet().removeIf(key -> key.day() < day);
		Key key = new Key(player, villageId, day);
		int before = lost.getOrDefault(key, 0);
		if (before >= MOST_EACH_DAY) {
			return false;
		}
		lost.put(key, before + loss);
		return true;
	}
}
