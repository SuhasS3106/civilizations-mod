package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BuildingDefinitions extends SimpleJsonResourceReloadListener<BuildingDefinition> {
	private static final Logger LOGGER = LoggerFactory.getLogger(BuildingDefinitions.class);
	private static final String DIRECTORY = "civ_building";

	private volatile Map<String, BuildingDefinition> byId = Map.of();

	public BuildingDefinitions() {
		super(DefinitionCodecs.BUILDING, FileToIdConverter.json(DIRECTORY));
	}

	public Optional<BuildingDefinition> get(String id) {
		return Optional.ofNullable(byId.get(id));
	}

	public Collection<BuildingDefinition> all() {
		return byId.values();
	}

	@Override
	protected void apply(Map<Identifier, BuildingDefinition> loaded, ResourceManager resourceManager, ProfilerFiller profiler) {
		Map<String, BuildingDefinition> next = new HashMap<>();
		for (Map.Entry<Identifier, BuildingDefinition> entry : loaded.entrySet()) {
			BuildingDefinition definition = entry.getValue();
			if (!definition.id().equals(entry.getKey().toString())) {
				LOGGER.error("Building definition {} declares the id {}; skipped", entry.getKey(), definition.id());
			} else {
				next.put(definition.id(), definition);
			}
		}
		byId = Collections.unmodifiableSortedMap(new TreeMap<>(next));
		LOGGER.info("Loaded {} building definitions", byId.size());
	}
}
