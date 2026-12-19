package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CivWorldState {
	public static final int SCHEMA_VERSION = 2;

	public int schemaVersion = SCHEMA_VERSION;
	public final List<Kingdom> kingdoms = new ArrayList<>();
	public final List<Village> villages = new ArrayList<>();
	public long lastTick;
	public RailNetwork rail = new RailNetwork();

	public CivWorldState copy() {
		CivWorldState s = new CivWorldState();
		s.schemaVersion = schemaVersion;
		kingdoms.forEach(k -> s.kingdoms.add(k.copy()));
		villages.forEach(v -> s.villages.add(v.copy()));
		s.lastTick = lastTick;
		s.rail = rail.copy();
		return s;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof CivWorldState s
			&& schemaVersion == s.schemaVersion
			&& kingdoms.equals(s.kingdoms)
			&& villages.equals(s.villages)
			&& lastTick == s.lastTick
			&& rail.equals(s.rail);
	}

	@Override
	public int hashCode() {
		return Objects.hash(schemaVersion, kingdoms, villages, lastTick, rail);
	}
}
