package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Missing;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.research.Topic;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class KingResearch {
	public static final long RESERVE = 200;

	private KingResearch() {
	}

	static Optional<KingOrder> order(CivWorldState state, Kingdom kingdom, TopicTree topics) {
		if (topics.all().isEmpty() || Knowledge.libraryLevel(state, kingdom) == 0) {
			return Optional.empty();
		}
		return next(state, kingdom, topics).map(KingOrder.Research::new);
	}

	public static Optional<String> next(CivWorldState state, Kingdom kingdom, TopicTree topics) {
		Optional<Village> capital = Villages.byId(state, kingdom.capitalId);
		boolean busy = Research.of(state, kingdom.id).filter(r -> !r.active.isEmpty() || !r.queue.isEmpty()).isPresent();
		if (capital.isEmpty() || busy) {
			return Optional.empty();
		}
		return goal(state, kingdom, topics)
			.filter(topic -> topics.missing(topic, state, kingdom).isEmpty() && keepsTheReserve(topic, capital.get()))
			.map(Topic::id);
	}

	static long metalOfTheGoal(CivWorldState state, Kingdom kingdom, TopicTree topics) {
		return Knowledge.libraryLevel(state, kingdom) == 0 ? 0 : goal(state, kingdom, topics).stream()
			.flatMap(topic -> topic.cost().stream()).filter(cost -> Goods.METAL.equals(cost.good()))
			.mapToLong(Cost::amount).sum();
	}

	private static Optional<Topic> goal(CivWorldState state, Kingdom kingdom, TopicTree topics) {
		Set<String> finished = Research.finished(state, kingdom.id);
		List<Topic> wishes = topics.all().stream()
			.filter(topic -> !finished.contains(topic.id()) && topics.hasEra(kingdom, topic))
			.sorted(Comparator.comparing(Topic::last)
				.thenComparingInt(topic -> rank(kingdom.personality, topic.branch())).thenComparingInt(Topic::row))
			.toList();
		for (Topic wish : wishes) {
			Topic first = firstStep(wish, topics, finished);
			List<Missing> missing = topics.missing(first, state, kingdom);
			if (missing.stream().allMatch(m -> m.kind() == Missing.Kind.GOODS)) {
				return Optional.of(first);
			}
		}
		return Optional.empty();
	}

	private static Topic firstStep(Topic wish, TopicTree topics, Set<String> finished) {
		return wish.needs().stream()
			.filter(need -> !finished.contains(need))
			.flatMap(need -> topics.topic(need).stream())
			.findFirst()
			.map(need -> firstStep(need, topics, finished))
			.orElse(wish);
	}

	private static boolean keepsTheReserve(Topic topic, Village capital) {
		long coins = topic.cost().stream().filter(c -> Goods.COINS.equals(c.good())).mapToLong(Cost::amount).sum();
		return capital.treasury.balance() - coins >= RESERVE;
	}

	private static int rank(Personality personality, String branch) {
		List<String> order = switch (personality) {
			case AGGRESSIVE -> List.of("soldiers", "artillery", "vehicles", "aircraft", "tactics", "ships", "messages");
			case DEFENSIVE -> List.of("defences", "soldiers", "artillery", "messages", "tactics", "aircraft", "vehicles");
			case TRADER -> List.of("messages", "ships", "defences", "soldiers", "tactics", "vehicles", "artillery");
		};
		int rank = order.indexOf(branch);
		return rank < 0 ? order.size() : rank;
	}
}
