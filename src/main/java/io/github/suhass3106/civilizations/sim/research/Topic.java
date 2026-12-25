package io.github.suhass3106.civilizations.sim.research;

import io.github.suhass3106.civilizations.sim.construction.Cost;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record Topic(String id, String branch, String era, int row, int knowledge, List<Cost> cost, int hours,
		List<String> needs, Map<String, Integer> buildings, int libraryLevel, List<String> unlocks, String startsEra,
		List<String> kingBuilds, Map<String, String> kingAnswers) {
	public static final long HOUR_TICKS = 1000;

	public Topic(String id, String branch, String era, int row, int knowledge, List<Cost> cost, int hours,
			List<String> needs, Map<String, Integer> buildings, int libraryLevel, List<String> unlocks, String startsEra) {
		this(id, branch, era, row, knowledge, cost, hours, needs, buildings, libraryLevel, unlocks, startsEra, List.of(),
			Map.of());
	}

	public Topic {
		kingBuilds = List.copyOf(kingBuilds);
		kingAnswers = new TreeMap<>(kingAnswers);
		cost = List.copyOf(cost);
		needs = List.copyOf(needs);
		buildings = new TreeMap<>(buildings);
		unlocks = List.copyOf(unlocks);
	}

	public boolean last() {
		return !startsEra.isEmpty();
	}

	public long ticks() {
		return hours * HOUR_TICKS;
	}

	Topic withEra(String newEra) {
		return new Topic(id, branch, newEra, row, knowledge, cost, hours, needs, buildings, libraryLevel, unlocks, startsEra,
			kingBuilds, kingAnswers);
	}

	Topic withNeeds(List<String> newNeeds) {
		return new Topic(id, branch, era, row, knowledge, cost, hours, newNeeds, buildings, libraryLevel, unlocks, startsEra,
			kingBuilds, kingAnswers);
	}

	public static List<Topic> ofEra(String era, List<Topic> topics) {
		return topics.stream().map(topic -> topic.withEra(era)).toList();
	}
}
