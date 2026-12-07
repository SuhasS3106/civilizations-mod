package io.github.suhass3106.civilizations.sim;

import java.util.Objects;
import java.util.TreeMap;

public final class Approval {
	double value = 50;
	final TreeMap<String, Double> factors = new TreeMap<>();

	public double value() {
		return value;
	}

	public void set(double newValue) {
		value = Math.clamp(newValue, 0, 100);
	}

	public Approval copy() {
		Approval a = new Approval();
		a.value = value;
		a.factors.putAll(factors);
		return a;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Approval a && value == a.value && factors.equals(a.factors);
	}

	@Override
	public int hashCode() {
		return Objects.hash(value, factors);
	}
}
