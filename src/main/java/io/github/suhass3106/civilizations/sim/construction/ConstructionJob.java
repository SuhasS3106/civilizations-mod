package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Building;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ConstructionJob {
	public enum Type {
		BUILD,
		UPGRADE,
		DEMOLISH
	}

	public final int id;
	public final Type type;
	public final Building target;
	public final Effects effects;
	private final List<WorkItem> items;
	private double labour;
	private int nextIndex;

	public ConstructionJob(int id, Type type, Building target, Effects effects, List<WorkItem> items) {
		this.id = id;
		this.type = type;
		this.target = target;
		this.effects = effects;
		this.items = List.copyOf(items);
	}

	public static ConstructionJob restore(int id, Type type, Building target, Effects effects, List<WorkItem> items,
			double labour, int nextIndex) {
		ConstructionJob j = new ConstructionJob(id, type, target, effects, items);
		j.labour = labour;
		j.nextIndex = nextIndex;
		return j;
	}

	public double labour() {
		return labour;
	}

	public List<WorkItem> items() {
		return items;
	}

	public int nextIndex() {
		return nextIndex;
	}

	public boolean done() {
		return nextIndex >= items.size();
	}

	public List<WorkItem> addLabour(double amount) {
		List<WorkItem> due = new ArrayList<>();
		if (done()) {
			return due;
		}
		labour += Math.max(0, amount);
		while (!done() && labour >= items.get(nextIndex).labour()) {
			labour -= items.get(nextIndex).labour();
			due.add(items.get(nextIndex));
			nextIndex++;
		}
		return due;
	}

	public ConstructionJob copy() {
		ConstructionJob j = new ConstructionJob(id, type, target, effects, items);
		j.labour = labour;
		j.nextIndex = nextIndex;
		return j;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ConstructionJob j
			&& id == j.id
			&& type == j.type
			&& target.equals(j.target)
			&& effects.equals(j.effects)
			&& items.equals(j.items)
			&& labour == j.labour
			&& nextIndex == j.nextIndex;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, type, target, nextIndex);
	}
}
