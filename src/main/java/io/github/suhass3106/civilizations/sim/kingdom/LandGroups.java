package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

final class LandGroups {
	private final LandSpread spread;
	private final Seats seats;
	private final Set<Long> fixed = new HashSet<>();
	private final Map<Long, Optional<String>> scraps = new HashMap<>();

	LandGroups(LandSpread spread, Seats seats) {
		this.spread = spread;
		this.seats = seats;
	}

	Optional<String> seat(ChunkKey chunk) {
		Optional<String> seat = spread.seat(chunk);
		if (seat.isEmpty() || isFixed(chunk)) {
			return seat;
		}
		return scraps.get(chunk.packed());
	}

	private boolean isFixed(ChunkKey chunk) {
		if (fixed.contains(chunk.packed())) {
			return true;
		}
		if (scraps.containsKey(chunk.packed())) {
			return false;
		}
		Set<Long> group = new HashSet<>();
		if (reachesAnchor(chunk, group)) {
			fixed.addAll(group);
			return true;
		}
		resolve(group);
		return false;
	}

	private boolean reachesAnchor(ChunkKey start, Set<Long> group) {
		Realm realm = realmAt(start).orElseThrow();
		Queue<ChunkKey> queue = new ArrayDeque<>(Set.of(start));
		group.add(start.packed());
		while (!queue.isEmpty()) {
			ChunkKey chunk = queue.remove();
			if (fixed.contains(chunk.packed()) || spread.isAnchor(chunk, realm)) {
				return true;
			}
			for (ChunkKey side : chunk.sides()) {
				if (realmAt(side).filter(realm::equals).isPresent() && group.add(side.packed())) {
					queue.add(side);
				}
			}
		}
		return false;
	}

	private void resolve(Set<Long> firstScrap) {
		Set<Long> cluster = new HashSet<>(firstScrap);
		Queue<Long> queue = new ArrayDeque<>(firstScrap);
		Map<String, Integer> sidesBySeat = new HashMap<>();
		int freeSides = 0;
		while (!queue.isEmpty()) {
			for (ChunkKey side : ChunkKey.unpack(queue.remove()).sides()) {
				if (cluster.contains(side.packed())) {
					continue;
				}
				Optional<String> seat = spread.seat(side);
				if (seat.isEmpty()) {
					freeSides++;
					continue;
				}
				Set<Long> neighbour = new HashSet<>();
				if (reachesAnchor(side, neighbour)) {
					fixed.addAll(neighbour);
					sidesBySeat.merge(seat.get(), 1, Integer::sum);
				} else {
					cluster.addAll(neighbour);
					queue.addAll(neighbour);
				}
			}
		}
		int free = freeSides;
		Optional<String> winner = LongestBorder.of(sidesBySeat, seats)
			.filter(border -> border.sides() > free)
			.map(LongestBorder::seat);
		cluster.forEach(chunk -> scraps.put(chunk, winner));
	}

	private Optional<Realm> realmAt(ChunkKey chunk) {
		return spread.seat(chunk).map(seats::realmOf);
	}
}
