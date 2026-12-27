package io.github.suhass3106.civilizations.client.screen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class ScrollPositions<K> {
	private final Map<K, List<Double>> kept = new HashMap<>();

	void keep(K page, List<Double> offsets) {
		kept.put(page, List.copyOf(offsets));
	}

	List<Double> of(K page) {
		return kept.getOrDefault(page, List.of());
	}
}
