package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Map;
import java.util.OptionalInt;

public record StandingBlocks(Map<Pos, String> blocks, OptionalInt groundY) {
	public static final StandingBlocks NONE = overWater(Map.of());

	public StandingBlocks {
		blocks = Map.copyOf(blocks);
	}

	public static StandingBlocks onLand(Map<Pos, String> blocks, int groundY) {
		return new StandingBlocks(blocks, OptionalInt.of(groundY));
	}

	public static StandingBlocks overWater(Map<Pos, String> blocks) {
		return new StandingBlocks(blocks, OptionalInt.empty());
	}

	String remainsAt(Pos pos) {
		return groundY.isPresent() && pos.y() <= groundY.getAsInt()
			? ConstructionPlanner.FILL_BLOCK : ConstructionPlanner.AIR;
	}
}
