package io.github.suhass3106.civilizations.sim.military;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class MilitaryState {
	public int lastId;
	public final List<Army> armies = new ArrayList<>();
	public final List<Craft> crafts = new ArrayList<>();
	public final List<Battle> battles = new ArrayList<>();
	public final List<War> wars = new ArrayList<>();
	public final List<Appointment> appointments = new ArrayList<>();
	public final Map<String, String> switches = new TreeMap<>();

	public int newId() {
		return ++lastId;
	}

	public MilitaryState copy() {
		MilitaryState m = new MilitaryState();
		m.lastId = lastId;
		armies.forEach(a -> m.armies.add(a.copy()));
		crafts.forEach(c -> m.crafts.add(c.copy()));
		battles.forEach(b -> m.battles.add(b.copy()));
		wars.forEach(w -> m.wars.add(w.copy()));
		m.appointments.addAll(appointments);
		m.switches.putAll(switches);
		return m;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof MilitaryState m
			&& lastId == m.lastId
			&& armies.equals(m.armies)
			&& crafts.equals(m.crafts)
			&& battles.equals(m.battles)
			&& wars.equals(m.wars)
			&& appointments.equals(m.appointments)
			&& switches.equals(m.switches);
	}

	@Override
	public int hashCode() {
		return Objects.hash(lastId, armies, crafts, battles, wars, appointments, switches);
	}
}
