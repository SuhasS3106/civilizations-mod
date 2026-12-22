package io.github.suhass3106.civilizations.realm;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class BackgroundCache<K, V> {
	private static final Logger LOGGER = LoggerFactory.getLogger(BackgroundCache.class);

	private final Executor executor;
	private final int maxPending;
	private final Cache<K, V> ready;
	private final Set<K> pending = ConcurrentHashMap.newKeySet();
	private final Set<K> failed = ConcurrentHashMap.newKeySet();

	BackgroundCache(Executor executor, int maxReady, int maxPending) {
		this.executor = executor;
		this.maxPending = maxPending;
		this.ready = CacheBuilder.newBuilder().maximumSize(maxReady).build();
	}

	Optional<V> get(K key, Supplier<V> compute) {
		V known = ready.getIfPresent(key);
		if (known == null && pending.size() < maxPending && !failed.contains(key) && pending.add(key)) {
			submit(key, compute);
		}
		return Optional.ofNullable(known);
	}

	private void submit(K key, Supplier<V> compute) {
		try {
			executor.execute(() -> {
				try {
					ready.put(key, compute.get());
				} catch (RuntimeException broken) {
					failed.add(key);
					LOGGER.error("The map forecast failed for {}", key, broken);
				} finally {
					pending.remove(key);
				}
			});
		} catch (RejectedExecutionException stopped) {
			pending.remove(key);
		}
	}
}
