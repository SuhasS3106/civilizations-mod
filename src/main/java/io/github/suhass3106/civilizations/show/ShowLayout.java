package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.show.LitRule;
import java.util.List;
import java.util.Map;

record ShowLayout(String building, Map<Pos, String> fires) {
	static final ShowLayout EMPTY = new ShowLayout("", Map.of());
	private static final String BURNS = "lit=true";

	static ShowLayout of(String definitionId, Template template) {
		String building = definitionId.substring(definitionId.indexOf(':') + 1);
		List<Map.Entry<Pos, String>> burning = template.blocks().entrySet().stream()
			.filter(entry -> entry.getValue().contains(BURNS))
			.map(entry -> Map.entry(entry.getKey(), BlockStrings.id(entry.getValue())))
			.filter(entry -> LitRule.follows(building, entry.getValue())).toList();
		return new ShowLayout(building, Map.ofEntries(burning.toArray(Map.Entry[]::new)));
	}
}
