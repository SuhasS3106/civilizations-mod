package io.github.suhass3106.civilizations.sim.research;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.research.Missing.Kind;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public final class TopicTree {
	public static final TopicTree EMPTY = new TopicTree(List.of(), id -> EraType.UNKNOWN);

	private final Map<String, Topic> topics = new LinkedHashMap<>();
	private final Function<String, EraType> eras;

	public TopicTree(Collection<Topic> loaded, Function<String, EraType> eras) {
		this.eras = eras;
		loaded.stream()
			.sorted(Comparator.comparingInt((Topic t) -> eras.apply(t.era()).order()).thenComparing(Topic::last)
				.thenComparingInt(Topic::row).thenComparing(Topic::id))
			.map(topic -> topic.last() ? topic.withNeeds(othersOfItsEra(topic, loaded)) : topic)
			.forEach(topic -> topics.put(topic.id(), topic));
	}

	private static List<String> othersOfItsEra(Topic last, Collection<Topic> all) {
		return all.stream().filter(t -> t.era().equals(last.era()) && !t.last()).map(Topic::id).sorted().toList();
	}

	public Optional<Topic> topic(String id) {
		return Optional.ofNullable(topics.get(id));
	}

	public Collection<Topic> all() {
		return topics.values();
	}

	public boolean hasEra(Kingdom kingdom, Topic topic) {
		return eras.apply(kingdom.era).reaches(eras.apply(topic.era()));
	}

	public static List<String> check(Collection<Topic> topics) {
		List<String> problems = new ArrayList<>();
		Map<String, Topic> byId = new LinkedHashMap<>();
		Set<String> erasWithALast = new HashSet<>();
		for (Topic topic : topics) {
			if (byId.put(topic.id(), topic) != null) {
				problems.add(topic.id() + ": two topics have this id");
			}
			if (topic.last() && !erasWithALast.add(topic.era())) {
				problems.add(topic.id() + ": the era " + topic.era() + " has two last topics");
			}
		}
		for (Topic topic : topics) {
			for (String need : topic.needs()) {
				if (!byId.containsKey(need)) {
					problems.add(topic.id() + ": needs the unknown topic " + need);
				}
			}
			if (needsItself(topic, byId)) {
				problems.add(topic.id() + ": needs itself");
			}
		}
		return problems;
	}

	private static boolean needsItself(Topic topic, Map<String, Topic> byId) {
		Set<String> seen = new HashSet<>();
		List<String> open = new ArrayList<>(topic.needs());
		while (!open.isEmpty()) {
			String next = open.removeLast();
			if (next.equals(topic.id())) {
				return true;
			}
			if (seen.add(next) && byId.containsKey(next)) {
				open.addAll(byId.get(next).needs());
			}
		}
		return false;
	}

	public List<Missing> missing(Topic topic, CivWorldState state, Kingdom kingdom) {
		List<Missing> missing = new ArrayList<>();
		if (!hasEra(kingdom, topic)) {
			missing.add(new Missing(Kind.ERA, topic.era(), 1, 0));
		}
		Set<String> finished = Research.finished(state, kingdom.id);
		topic.needs().stream().filter(need -> !finished.contains(need))
			.forEach(need -> missing.add(new Missing(Kind.TOPIC, need, 1, 0)));
		int knowledge = (int) Knowledge.of(state, kingdom);
		if (knowledge < topic.knowledge()) {
			missing.add(new Missing(Kind.KNOWLEDGE, "", topic.knowledge(), knowledge));
		}
		int library = Knowledge.libraryLevel(state, kingdom);
		if (library < topic.libraryLevel()) {
			missing.add(new Missing(Kind.LIBRARY, "", topic.libraryLevel(), library));
		}
		topic.buildings().forEach((building, wanted) -> {
			int level = Knowledge.level(state, kingdom, building);
			if (level < wanted) {
				missing.add(new Missing(Kind.BUILDING, building, wanted, level));
			}
		});
		Villages.byId(state, kingdom.capitalId).ifPresent(capital -> addGoods(missing, topic.cost(), capital));
		return missing;
	}

	private static void addGoods(List<Missing> missing, List<Cost> costs, Village capital) {
		costs.stream().filter(cost -> !cost.canPay(capital))
			.forEach(cost -> missing.add(new Missing(Kind.GOODS, cost.good(), cost.amount(), cost.available(capital))));
	}
}
