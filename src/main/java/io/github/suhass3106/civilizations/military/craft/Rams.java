package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.HullBoxes;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming;
import io.github.suhass3106.civilizations.sim.military.craft.Ramming.Mover;
import net.minecraft.server.level.ServerLevel;

final class Rams {
	private Rams() {
	}

	static void check(ServerLevel level, CraftBody body) {
		if (body.driver().isEmpty() && !body.fliesEmpty() || !HullBoxes.isSolid(body.shape())) {
			return;
		}
		for (CraftBody other : CraftCollision.others(body)) {
			if (body.isRemoved()) {
				return;
			}
			if (Ramming.touches(body.mover(), other.mover()) && body.startsToTouch(other)) {
				hit(level, body, other);
			}
		}
	}

	private static void hit(ServerLevel level, CraftBody body, CraftBody other) {
		Mover one = body.mover();
		Mover two = other.mover();
		double speed = Ramming.hitSpeed(one, two);
		CraftHits.ram(level, other, body, Ramming.lostShare(two.shape(), one.shape(), speed));
		CraftHits.ram(level, body, other, Ramming.lostShare(one.shape(), two.shape(), speed));
	}
}
