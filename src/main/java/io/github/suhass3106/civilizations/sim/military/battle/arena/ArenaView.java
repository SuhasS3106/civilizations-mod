package io.github.suhass3106.civilizations.sim.military.battle.arena;

import java.util.List;

public record ArenaView(ArenaFighter self, ArenaFighter target, boolean targetSeen, List<ArenaFighter> friends,
		List<ArenaFighter> enemies, ArenaGround ground, int tick) {
	public double distance() {
		return self.distance(target);
	}

	public ArenaFighter nearest() {
		return self.nearestOf(enemies);
	}
}
