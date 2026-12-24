package io.github.suhass3106.civilizations.sim.military;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class MilitaryState {
	public int lastId;
	public final List<Army> armies = new ArrayList<>();
	public final List<Craft> crafts = new ArrayList<>();
	public final List<Battle> battles = new ArrayList<>();

	public int newId() {
		return ++lastId;
	}

	public MilitaryState copy() {
		MilitaryState m = new MilitaryState();
		m.lastId = lastId;
		armies.forEach(a -> m.armies.add(a.copy()));
		crafts.forEach(c -> m.crafts.add(c.copy()));
		battles.forEach(b -> m.battles.add(b.copy()));
		return m;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof MilitaryState m
			&& lastId == m.lastId
			&& armies.equals(m.armies)
			&& crafts.equals(m.crafts)
			&& battles.equals(m.battles);
	}

	@Override
	public int hashCode() {
		return Objects.hash(lastId, armies, crafts, battles);
	}
}
