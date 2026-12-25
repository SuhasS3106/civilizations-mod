package io.github.suhass3106.civilizations.sim.military.siege;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class SiegeDamage {
	public final Map<StructureId, StructureDamage> structures = new TreeMap<>();
	public final Map<Integer, Gate> gates = new TreeMap<>();

	public SiegeDamage copy() {
		SiegeDamage copy = new SiegeDamage();
		copy.structures.putAll(structures);
		copy.gates.putAll(gates);
		return copy;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof SiegeDamage other && structures.equals(other.structures) && gates.equals(other.gates);
	}

	@Override
	public int hashCode() {
		return Objects.hash(structures, gates);
	}
}
