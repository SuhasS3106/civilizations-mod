package io.github.suhass3106.civilizations.sim.research;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EraPaceTest {
	private static final List<String> ERAS = List.of("medieval", "gunpowder", "industrial", "machine", "modern");
	private static final Map<String, Integer> MOST_HOURS = Map.of("medieval", 216, "gunpowder", 288, "industrial", 432,
		"machine", 576, "modern", 648);

	private static List<Topic> topics(String era) {
		return ResearchScene.TOPICS.stream().filter(topic -> topic.era().equals(era)).toList();
	}

	private static int hours(String era) {
		return topics(era).stream().mapToInt(Topic::hours).sum();
	}

	@Test
	void eraStaysBelowItsMaximum() {
		ERAS.forEach(era -> assertTrue(hours(era) <= MOST_HOURS.get(era), era + " takes " + hours(era) + " hours"));
	}

	@Test
	void eachEraIsLongerThanTheOneBefore() {
		for (int i = 1; i < ERAS.size(); i++) {
			assertTrue(hours(ERAS.get(i)) > hours(ERAS.get(i - 1)), ERAS.get(i) + " takes " + hours(ERAS.get(i)));
		}
	}

	@Test
	void topicThatStartsAnEraIsTheLongestOfItsEra() {
		for (Topic last : ResearchScene.TOPICS.stream().filter(Topic::last).toList()) {
			assertTrue(topics(last.era()).stream().allMatch(topic -> topic.hours() <= last.hours()), last.id());
		}
	}
}
