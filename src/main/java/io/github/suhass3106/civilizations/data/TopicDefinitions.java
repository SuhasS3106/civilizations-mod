package io.github.suhass3106.civilizations.data;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.persist.TopicCodecs;
import io.github.suhass3106.civilizations.sim.research.Topic;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TopicDefinitions extends SimplePreparableReloadListener<List<Topic>> {
	public static final String ID = "topics";
	private static final Logger LOGGER = LoggerFactory.getLogger(TopicDefinitions.class);

	private volatile TopicTree tree = TopicTree.EMPTY;

	public TopicTree tree() {
		return tree;
	}

	@Override
	protected List<Topic> prepare(ResourceManager resources, ProfilerFiller profiler) {
		Map<Identifier, List<Topic>> files = new TreeMap<>();
		SimpleJsonResourceReloadListener.scanDirectory(resources, FileToIdConverter.json("civ_topic"), JsonOps.INSTANCE,
			TopicCodecs.ERA_FILE, files);
		return files.values().stream().flatMap(List::stream).toList();
	}

	@Override
	protected void apply(List<Topic> topics, ResourceManager resources, ProfilerFiller profiler) {
		List<String> problems = TopicTree.check(topics);
		if (!problems.isEmpty()) {
			problems.forEach(problem -> LOGGER.error("Topic {}", problem));
			LOGGER.error("The topics have errors; the last correct topics stay");
			return;
		}
		tree = new TopicTree(topics, id -> CivilizationsMod.MILITARY.catalog().era(id));
		LOGGER.info("Loaded {} topics", topics.size());
	}
}
