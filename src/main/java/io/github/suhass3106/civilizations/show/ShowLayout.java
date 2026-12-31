package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.sim.Ids;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.show.LitRule;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.state.BlockState;

record ShowLayout(String building, Map<Pos, String> fires, Map<Pos, BlockState> anchors, List<Pos> bells, Pos roof) {
	static final ShowLayout EMPTY = new ShowLayout("", Map.of(), Map.of(), List.of(), new Pos(0, 0, 0));
	private static final String BURNS = "lit=true";
	private static final String OPEN = "open=true";
	private static final String BELL = "minecraft:bell";

	static ShowLayout of(String definitionId, Template template) {
		String building = Ids.path(definitionId);
		Map<Pos, String> fires = new HashMap<>();
		Map<Pos, BlockState> anchors = new HashMap<>();
		template.blocks().forEach((pos, block) -> {
			if (MovingParts.isAnchor(block)) {
				BlockStrings.parse(block).ifPresent(state -> anchors.put(pos, state));
			} else if ((block.contains(BURNS) || block.contains(OPEN)) && LitRule.follows(building, BlockNames.id(block))) {
				fires.put(pos, BlockNames.id(block));
			}
		});
		List<Pos> bells = template.blocks().entrySet().stream()
			.filter(entry -> BlockNames.id(entry.getValue()).equals(BELL)).map(Map.Entry::getKey)
			.sorted(Comparator.comparingInt(Pos::y).reversed()).toList();
		return new ShowLayout(building, fires, anchors, bells, roof(template));
	}

	private static Pos roof(Template template) {
		double middleX = template.footprint().stream().mapToInt(Pos::x).average().orElse(0);
		double middleZ = template.footprint().stream().mapToInt(Pos::z).average().orElse(0);
		return template.blocks().keySet().stream()
			.min(Comparator.<Pos>comparingDouble(pos -> Math.abs(pos.x() - middleX) + Math.abs(pos.z() - middleZ))
				.thenComparing(Comparator.comparingInt(Pos::y).reversed()))
			.orElse(new Pos(0, 0, 0));
	}
}
