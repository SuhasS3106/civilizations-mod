package io.github.suhass3106.civilizations.sim.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.TopicCodecs;
import io.github.suhass3106.civilizations.sim.research.Missing.Kind;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TopicTreeTest {
	private static final Set<String> COAST = Set.of("civilizations:dock", "civilizations:shipyard");
	private static final List<String> ERAS = List.of("medieval", "gunpowder", "industrial", "machine", "modern");

	private static Topic simple(String id, List<String> needs, String startsEra) {
		return new Topic(id, "soldiers", "medieval", 1, 0, List.of(), 1, needs, java.util.Map.of(), 1, List.of(), startsEra);
	}

	@Test
	void theDataHasNoProblems() {
		assertEquals(List.of(), TopicTree.check(ResearchScene.TOPICS));
		assertEquals(List.of(11L, 8L, 11L, 11L, 9L), ERAS.stream()
			.map(era -> ResearchScene.TOPICS.stream().filter(t -> t.era().equals(era)).count()).toList());
	}

	@Test
	void treeHasNoCircle() {
		Topic a = simple("a", List.of("b"), "");
		Topic b = simple("b", List.of("a"), "");
		assertEquals(List.of("a: needs itself", "b: needs itself"), TopicTree.check(List.of(a, b)));
	}

	@Test
	void unknownNeedsAndDoubleIdsAreProblems() {
		assertEquals(1, TopicTree.check(List.of(simple("a", List.of("x"), ""))).size());
		assertEquals(1, TopicTree.check(List.of(simple("a", List.of(), ""), simple("a", List.of(), ""))).size());
		assertEquals(1, TopicTree.check(List.of(simple("a", List.of(), "x"), simple("b", List.of(), "y"))).size());
	}

	@Test
	void lastTopicNeedsAllOthersOfItsEra() {
		for (int i = 0; i < ERAS.size() - 1; i++) {
			String era = ERAS.get(i);
			Topic last = ResearchScene.TREE.all().stream().filter(t -> t.era().equals(era) && t.last()).findFirst().orElseThrow();
			assertEquals(ERAS.get(i + 1), last.startsEra());
			assertEquals(ResearchScene.TOPICS.stream().filter(t -> t.era().equals(era) && !t.last()).map(Topic::id)
				.collect(Collectors.toSet()), Set.copyOf(last.needs()));
		}
		assertTrue(ResearchScene.TOPICS.stream().noneMatch(t -> t.era().equals("modern") && t.last()));
	}

	@Test
	void noTopicNeedsACoast() {
		ResearchScene.TOPICS.forEach(topic ->
			assertTrue(topic.buildings().keySet().stream().noneMatch(COAST::contains), topic.id()));
	}

	@Test
	void everyTopicHasAName() throws IOException {
		String texts = Files.readString(Path.of("src/main/resources/assets/civilizations/lang/en_us.json"));
		ResearchScene.TOPICS.forEach(topic ->
			assertTrue(texts.contains("\"civilizations.topic." + topic.id() + "\""), topic.id()));
	}

	@Test
	void topicsGetHarderWithEachEra() {
		int highest = 0;
		for (String era : ERAS) {
			List<Topic> topics = ResearchScene.TOPICS.stream().filter(t -> t.era().equals(era)).toList();
			assertTrue(topics.stream().mapToInt(Topic::knowledge).min().orElseThrow() > highest, era);
			highest = topics.stream().mapToInt(Topic::knowledge).max().orElseThrow();
		}
	}

	@Test
	void missingNamesEachReason() {
		ResearchScene scene = new ResearchScene();
		var kingdom = scene.scene.kingdom("Poor", 5);
		Set<Kind> kinds = ResearchScene.TREE.missing(ResearchScene.topic("steam_and_steel"), scene.state, kingdom).stream()
			.map(Missing::kind).collect(Collectors.toSet());
		assertEquals(Set.of(Kind.values()), kinds);
		assertTrue(ResearchScene.TREE.missing(ResearchScene.topic("spearmen"), scene.state, scene.learned("Rich")).isEmpty());
	}

	@Test
	void topicFileSurvivesItsCodec() {
		List<Topic> medieval = ResearchScene.TOPICS.stream().filter(t -> t.era().equals("medieval")).toList();
		var json = TopicCodecs.ERA_FILE.encodeStart(JsonOps.INSTANCE, medieval).getOrThrow();
		assertEquals(medieval, TopicCodecs.ERA_FILE.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertFalse(TopicCodecs.ERA_FILE.parse(JsonOps.INSTANCE, JsonParser.parseString(
			"{\"era\":\"medieval\",\"topics\":[{\"id\":\"x\"}]}")).isSuccess());
	}
}
