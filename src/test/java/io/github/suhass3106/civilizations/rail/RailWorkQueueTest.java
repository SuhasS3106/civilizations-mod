package io.github.suhass3106.civilizations.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailWorkQueueTest {
	private static final ChunkKey A = new ChunkKey(0, 0);
	private static final ChunkKey B = new ChunkKey(5, 5);

	private final List<WorkItem> applied = new ArrayList<>();
	private final List<Integer> completed = new ArrayList<>();

	private static Bucket bucket(int entry, ChunkKey chunk, int items) {
		ArrayDeque<WorkItem> deque = new ArrayDeque<>();
		for (int i = 0; i < items; i++) {
			deque.add(new WorkItem(WorkKind.PLACE, new Pos(chunk.x() * 16, 64 + i, chunk.z() * 16), "minecraft:stone", 1));
		}
		return new Bucket(1, entry, 10.0 * (entry + 1), chunk, deque, false);
	}

	private int drain(RailWorkQueue queue, Set<ChunkKey> loaded, int budget) {
		return queue.drain(loaded::contains, budget, (b, item) -> applied.add(item), b -> completed.add(b.entry()));
	}

	@Test
	void unloadedBucketBlocksNothing() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.add(bucket(0, A, 3));
		queue.add(bucket(1, B, 3));
		assertEquals(3, drain(queue, Set.of(B), 100));
		assertEquals(List.of(1), completed);
		assertTrue(queue.has(1, 0));
	}

	@Test
	void drainUsesAtMostTheBudget() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.add(bucket(0, A, 10));
		queue.add(bucket(1, A, 10));
		assertEquals(15, drain(queue, Set.of(A), 15));
		assertEquals(15, applied.size());
	}

	@Test
	void completedFiresOnlyWhenTheBucketIsEmpty() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.add(bucket(0, A, 5));
		drain(queue, Set.of(A), 4);
		assertEquals(List.of(), completed);
		drain(queue, Set.of(A), 4);
		assertEquals(List.of(0), completed);
		assertFalse(queue.has(1, 0));
	}

	@Test
	void stampedToMovesOnlyWhenTheBucketIsEmpty() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.add(bucket(0, A, 6));
		drain(queue, Set.of(A), 3);
		assertEquals(List.of(), completed);
		queue.clear();
		drain(queue, Set.of(A), 100);
		assertEquals(List.of(), completed);
	}

	@Test
	void oneBucketForEachEntry() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.add(bucket(2, A, 1));
		assertTrue(queue.has(1, 2));
		assertFalse(queue.has(1, 3));
	}

	@Test
	void emptyBucketCompletesWithoutBudget() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.add(bucket(0, A, 0));
		drain(queue, Set.of(A), 0);
		assertEquals(List.of(0), completed);
	}

	@Test
	void removeEdgeAndClearReleaseHeldEdges() {
		RailWorkQueue queue = new RailWorkQueue();
		queue.hold(1, true);
		queue.hold(2, true);
		queue.removeEdge(1);
		assertFalse(queue.heldEdges().contains(1));
		assertTrue(queue.heldEdges().contains(2));
		queue.add(new Bucket(1, 0, 10.0, A, new ArrayDeque<>(List.of(
			new WorkItem(WorkKind.PLACE, new Pos(0, 64, 0), "minecraft:stone", 1))), true));
		assertEquals(1, drain(queue, Set.of(A), 10));
		queue.clear();
		assertTrue(queue.heldEdges().isEmpty());
	}
}
