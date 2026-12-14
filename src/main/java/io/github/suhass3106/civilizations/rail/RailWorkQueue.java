package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class RailWorkQueue {
	private final List<Bucket> buckets = new ArrayList<>();

	public boolean has(int edgeId, int entry) {
		return buckets.stream().anyMatch(b -> b.edgeId() == edgeId && b.entry() == entry);
	}

	public boolean hasEdge(int edgeId) {
		return buckets.stream().anyMatch(b -> b.edgeId() == edgeId);
	}

	public Optional<Bucket> bucket(int edgeId, int entry) {
		return buckets.stream().filter(b -> b.edgeId() == edgeId && b.entry() == entry).findFirst();
	}

	public void add(Bucket bucket) {
		buckets.add(bucket);
	}

	public void removeEdge(int edgeId) {
		buckets.removeIf(b -> b.edgeId() == edgeId);
	}

	public int drain(Predicate<ChunkKey> loaded, int budget, BiConsumer<Bucket, WorkItem> apply,
			Consumer<Bucket> completed) {
		int applied = 0;
		Iterator<Bucket> it = buckets.iterator();
		while (it.hasNext()) {
			Bucket bucket = it.next();
			if (!loaded.test(bucket.chunk())) {
				continue;
			}
			while (applied < budget && !bucket.items().isEmpty()) {
				apply.accept(bucket, bucket.items().poll());
				applied++;
			}
			if (bucket.items().isEmpty()) {
				it.remove();
				completed.accept(bucket);
			}
		}
		return applied;
	}

	public void clear() {
		buckets.clear();
	}
}
