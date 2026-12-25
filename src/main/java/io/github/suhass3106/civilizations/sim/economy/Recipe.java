package io.github.suhass3106.civilizations.sim.economy;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public record Recipe(Map<String, Long> uses, long energy, String makes, long amount, long timesPerDay) {
	public Recipe {
		uses = Collections.unmodifiableMap(new TreeMap<>(uses));
	}

	public boolean makesEnergy() {
		return makes.equals(Goods.ENERGY);
	}

	long goodsAdded() {
		long used = uses.values().stream().mapToLong(Long::longValue).sum();
		return (makesEnergy() ? 0 : amount) - used;
	}
}
