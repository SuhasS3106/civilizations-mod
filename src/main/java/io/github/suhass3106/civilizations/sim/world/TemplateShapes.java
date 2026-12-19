package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.construction.Template;
import java.util.List;

public interface TemplateShapes {
	Template get(String templateId, int rotation);

	List<String> templates(String definitionId, int level);

	int buffer(String definitionId);
}
