package io.github.suhass3106.civilizations.sim.world;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class RecentMap<K, V> {
	private final Map<K, V> values;

	public RecentMap(int size) {
		values = new LinkedHashMap<>(64, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
				return size() > size;
			}
		};
	}

	public Optional<V> known(K key) {
		synchronized (values) {
			return Optional.ofNullable(values.get(key));
		}
	}

	public V get(K key, Function<K, V> calculation) {
		return known(key).orElseGet(() -> keepFirst(key, calculation.apply(key)));
	}

	public Map<K, V> copy() {
		synchronized (values) {
			return Map.copyOf(values);
		}
	}

	private V keepFirst(K key, V value) {
		synchronized (values) {
			V earlier = values.putIfAbsent(key, value);
			return earlier == null ? value : earlier;
		}
	}
}
