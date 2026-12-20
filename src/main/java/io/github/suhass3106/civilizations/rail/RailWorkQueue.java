package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class RailWorkQueue {
	private static final int ROUND_QUANTUM = 32;

	private final List<Bucket> buckets = new ArrayList<>();
	private final Set<Integer> heldEdges = new HashSet<>();

	public void hold(int edgeId, boolean held) {
		if (held) {
			heldEdges.add(edgeId);
		} else {
			heldEdges.remove(edgeId);
		}
	}

	public Set<Integer> heldEdges() {
		return Set.copyOf(heldEdges);
	}

	public Optional<Bucket> first(int edgeId) {
		return buckets.stream().filter(b -> b.edgeId() == edgeId).findFirst();
	}

	public int applyFront(Bucket bucket, int count, BiConsumer<Bucket, WorkItem> apply, Consumer<Bucket> completed) {
		int applied = 0;
		while (applied < count && !bucket.items().isEmpty()) {
			apply.accept(bucket, bucket.items().poll());
			applied++;
		}
		if (bucket.items().isEmpty() && buckets.remove(bucket)) {
			completed.accept(bucket);
		}
		return applied;
	}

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
		heldEdges.remove(edgeId);
	}

	public int drain(Predicate<ChunkKey> loaded, int budget, BiConsumer<Bucket, WorkItem> apply,
			Consumer<Bucket> completed) {
		int applied = 0;
		boolean progressed = true;
		while (progressed) {
			progressed = false;
			Iterator<Bucket> it = buckets.iterator();
			while (it.hasNext()) {
				Bucket bucket = it.next();
				if (!loaded.test(bucket.chunk())
						|| heldEdges.contains(bucket.edgeId()) && first(bucket.edgeId()).orElse(null) == bucket) {
					continue;
				}
				int step = 0;
				while (applied < budget && step < ROUND_QUANTUM && !bucket.items().isEmpty()) {
					apply.accept(bucket, bucket.items().poll());
					applied++;
					step++;
					progressed = true;
				}
				if (bucket.items().isEmpty()) {
					it.remove();
					completed.accept(bucket);
				}
			}
			if (applied >= budget) {
				break;
			}
		}
		return applied;
	}

	public void clear() {
		buckets.clear();
		heldEdges.clear();
	}
}
