package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.construction.Templates;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class GeneratorTemplates implements TemplateShapes {
	private final Templates templates;
	private final Map<String, BuildingDefinition> definitions;

	public GeneratorTemplates(Templates templates, Collection<BuildingDefinition> definitions) {
		this.templates = templates;
		this.definitions = definitions.stream().collect(Collectors.toMap(BuildingDefinition::id, Function.identity()));
	}

	@Override
	public Template get(String templateId, int rotation) {
		return templates.get(templateId, rotation)
			.orElseThrow(() -> new IllegalStateException("template " + templateId + " is missing or has no entrance"));
	}

	@Override
	public List<String> templates(String definitionId, int level) {
		return definition(definitionId).levels().get(level - 1).templates();
	}

	@Override
	public int buffer(String definitionId) {
		return definition(definitionId).buffer();
	}

	private BuildingDefinition definition(String id) {
		BuildingDefinition definition = definitions.get(id);
		if (definition == null) {
			throw new IllegalStateException("building definition " + id + " is missing");
		}
		return definition;
	}
}
