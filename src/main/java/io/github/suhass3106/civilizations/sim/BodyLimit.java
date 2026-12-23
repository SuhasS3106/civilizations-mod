package io.github.suhass3106.civilizations.sim;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class BodyLimit {
	private static final int MARGIN = 8;

	public record Candidate(long key, Pos pos, boolean needed) {
		public Candidate(long key, Pos pos) {
			this(key, pos, false);
		}

		private long distance(Pos player) {
			long dx = pos.x() - player.x();
			long dy = pos.y() - player.y();
			long dz = pos.z() - player.z();
			return dx * dx + dy * dy + dz * dz;
		}
	}

	private BodyLimit() {
	}

	public static Set<Long> select(List<Candidate> candidates, List<Pos> players, Set<Long> current, int limit) {
		if (players.isEmpty()) {
			return candidates.stream().map(Candidate::key).collect(Collectors.toSet());
		}
		Set<Long> selected = new HashSet<>();
		for (Pos player : players) {
			List<Long> nearest = candidates.stream()
				.sorted(Comparator.comparing(Candidate::needed).reversed()
					.thenComparingLong(c -> c.distance(player))
					.thenComparingLong(Candidate::key))
				.limit(limit + MARGIN)
				.map(Candidate::key)
				.toList();
			for (int place = 0; place < nearest.size(); place++) {
				if (place < limit || current.contains(nearest.get(place))) {
					selected.add(nearest.get(place));
				}
			}
		}
		return selected;
	}
}
