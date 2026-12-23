package io.github.suhass3106.civilizations.ui.view;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public record WaitingWork(String definitionId, int level, List<ViewPart.CostRow> cost) {
	public static List<WaitingWork> of(ViewPart.BuildPart part, int limit) {
		Stream<WaitingWork> upgrades = part.buildings().stream()
			.filter(b -> !b.busy())
			.flatMap(b -> b.next().stream()
				.filter(next -> !next.affordable() && met(next.requirements()))
				.map(next -> new WaitingWork(b.definitionId(), b.level() + 1, next.cost())));
		Stream<WaitingWork> orders = part.catalogue().stream()
			.filter(entry -> !entry.affordable() && met(entry.requirements()))
			.map(entry -> new WaitingWork(entry.id(), 1, entry.cost()));
		Set<WaitingWork> distinct = new LinkedHashSet<>(Stream.concat(upgrades, orders).toList());
		return distinct.stream()
			.sorted(Comparator.comparingLong(WaitingWork::missing).thenComparing(WaitingWork::definitionId))
			.limit(limit)
			.toList();
	}

	public long missing() {
		return cost.stream().mapToLong(row -> Math.max(0, row.amount() - row.have())).sum();
	}

	private static boolean met(List<ViewPart.RequirementRow> requirements) {
		return requirements.stream().allMatch(r -> r.have() >= r.min());
	}
}
