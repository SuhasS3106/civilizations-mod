package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.research.Topic;
import java.util.List;
import java.util.Map;

public final class TopicCodecs {
	private static final Codec<Topic> TOPIC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(Topic::id),
		Codec.STRING.optionalFieldOf("branch", "").forGetter(Topic::branch),
		Codec.intRange(1, 9).fieldOf("row").forGetter(Topic::row),
		Codec.intRange(0, Integer.MAX_VALUE).fieldOf("knowledge").forGetter(Topic::knowledge),
		DefinitionCodecs.COST.listOf().fieldOf("cost").forGetter(Topic::cost),
		Codec.intRange(1, 100_000).fieldOf("hours").forGetter(Topic::hours),
		Codec.STRING.listOf().optionalFieldOf("needs", List.of()).forGetter(Topic::needs),
		Codec.unboundedMap(Codec.STRING, Codec.intRange(1, 9)).optionalFieldOf("buildings", Map.of())
			.forGetter(Topic::buildings),
		Codec.intRange(1, 9).fieldOf("library").forGetter(Topic::libraryLevel),
		Codec.STRING.listOf().optionalFieldOf("unlocks", List.of()).forGetter(Topic::unlocks),
		Codec.STRING.optionalFieldOf("starts_era", "").forGetter(Topic::startsEra),
		Codec.STRING.listOf().optionalFieldOf("king_builds", List.of()).forGetter(Topic::kingBuilds),
		Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("king_answers", Map.of())
			.forGetter(Topic::kingAnswers)
	).apply(i, (id, branch, row, knowledge, cost, hours, needs, buildings, library, unlocks, startsEra, kingBuilds,
			kingAnswers) ->
		new Topic(id, branch, "", row, knowledge, cost, hours, needs, buildings, library, unlocks, startsEra,
			kingBuilds, kingAnswers)));

	public static final Codec<List<Topic>> ERA_FILE = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("era").forGetter((List<Topic> topics) -> topics.isEmpty() ? "" : topics.getFirst().era()),
		TOPIC.listOf().fieldOf("topics").forGetter(topics -> topics)
	).apply(i, Topic::ofEra));

	private TopicCodecs() {
	}
}
