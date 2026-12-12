package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.Building;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public final class BuildingChanges {
	public enum Kind {
		FINISHED,
		UPGRADED,
		DEMOLISHED
	}

	public record Seen(String definitionId, int level) {
	}

	public record Change(int id, String definitionId, int level, Kind kind) {
	}

	private BuildingChanges() {
	}

	public static Map<Integer, Seen> snapshot(List<Building> buildings) {
		Map<Integer, Seen> seen = new TreeMap<>();
		buildings.forEach(b -> seen.put(b.id(), new Seen(b.definitionId(), b.level())));
		return seen;
	}

	public static List<Change> between(Map<Integer, Seen> before, List<Building> after) {
		Map<Integer, Seen> now = snapshot(after);
		TreeSet<Integer> ids = new TreeSet<>(before.keySet());
		ids.addAll(now.keySet());
		List<Change> changes = new ArrayList<>();
		for (int id : ids) {
			Seen old = before.get(id);
			Seen current = now.get(id);
			if (current == null) {
				changes.add(new Change(id, old.definitionId(), old.level(), Kind.DEMOLISHED));
			} else if (old == null) {
				changes.add(new Change(id, current.definitionId(), current.level(), Kind.FINISHED));
			} else if (current.level() > old.level()) {
				changes.add(new Change(id, current.definitionId(), current.level(), Kind.UPGRADED));
			}
		}
		return changes;
	}
}
