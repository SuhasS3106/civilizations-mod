package io.github.suhass3106.civilizations.sim.show;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PartBudget {
	public static final int MAX_PARTS = 40;
	public static final int MAX_FACES = 8000;

	public record Candidate<T>(T part, double distance, int faces, int reach) {
	}

	private PartBudget() {
	}

	public static <T> Set<T> nearest(List<Candidate<T>> candidates) {
		Set<T> drawn = new HashSet<>();
		int faces = 0;
		for (Candidate<T> candidate : candidates.stream().filter(part -> part.faces() > 0)
				.filter(part -> part.distance() <= part.reach())
				.sorted(Comparator.comparingDouble(Candidate::distance)).limit(MAX_PARTS).toList()) {
			if (faces + candidate.faces() > MAX_FACES) {
				break;
			}
			faces += candidate.faces();
			drawn.add(candidate.part());
		}
		return drawn;
	}
}
