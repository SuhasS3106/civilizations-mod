package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.show.LitRule;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;

record ShowLayout(String building, Map<Pos, String> fires, Map<Pos, BlockState> anchors) {
	static final ShowLayout EMPTY = new ShowLayout("", Map.of(), Map.of());
	private static final String BURNS = "lit=true";

	static ShowLayout of(String definitionId, Template template) {
		String building = definitionId.substring(definitionId.indexOf(':') + 1);
		Map<Pos, String> fires = new HashMap<>();
		Map<Pos, BlockState> anchors = new HashMap<>();
		template.blocks().forEach((pos, block) -> {
			if (MovingParts.isAnchor(block)) {
				BlockStrings.parse(block).ifPresent(state -> anchors.put(pos, state));
			} else if (block.contains(BURNS) && LitRule.follows(building, BlockStrings.id(block))) {
				fires.put(pos, BlockStrings.id(block));
			}
		});
		return new ShowLayout(building, fires, anchors);
	}
}
