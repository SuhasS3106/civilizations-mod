package io.github.suhass3106.civilizations.sim.military;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class War {
	public final int id;
	public final Set<Integer> attackers = new TreeSet<>();
	public final Set<Integer> defenders = new TreeSet<>();
	public final String reason;
	public final long startTick;
	public final Map<Integer, Integer> score = new TreeMap<>();
	public final Set<Integer> occupied = new TreeSet<>();

	public War(int id, String reason, long startTick) {
		this.id = id;
		this.reason = reason;
		this.startTick = startTick;
	}

	public boolean opposes(int a, int b) {
		return attackers.contains(a) && defenders.contains(b) || attackers.contains(b) && defenders.contains(a);
	}

	public boolean unites(int a, int b) {
		return attackers.contains(a) && attackers.contains(b) || defenders.contains(a) && defenders.contains(b);
	}

	public War copy() {
		War w = new War(id, reason, startTick);
		w.attackers.addAll(attackers);
		w.defenders.addAll(defenders);
		w.score.putAll(score);
		w.occupied.addAll(occupied);
		return w;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof War w
			&& id == w.id
			&& attackers.equals(w.attackers)
			&& defenders.equals(w.defenders)
			&& reason.equals(w.reason)
			&& startTick == w.startTick
			&& score.equals(w.score)
			&& occupied.equals(w.occupied);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, attackers, defenders, reason, startTick, score, occupied);
	}
}
