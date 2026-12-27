package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerLevel;

public final class Crash {
	private static final double SOFT = 0.35;
	private static final double LEAST_POWER = 1;
	private static final double MOST_POWER = 6;
	private static final double LENGTH_FOR_ONE_POWER = 4;

	private Crash() {
	}

	public static float power(double length, double speed) {
		return speed < SOFT ? 0 : (float) Math.min(MOST_POWER, LEAST_POWER + length * speed / LENGTH_FOR_ONE_POWER);
	}

	static void into(ServerLevel level, CraftBody body, double speed) {
		if (explode(level, body, speed)) {
			CraftHits.smoke(level, body);
			body.discard();
		}
	}

	static void into(ServerLevel level, CivServer civ, CraftBody body, Craft craft, double speed) {
		if (explode(level, body, speed)) {
			CraftHits.destroy(level, civ, body, craft);
			civ.markDirty();
		}
	}

	private static boolean explode(ServerLevel level, CraftBody body, double speed) {
		float power = power(body.length(), speed);
		if (power <= 0) {
			return false;
		}
		Blasts.explode(level, body.position(), new Blast(power, Blasts.LARGEST_RADIUS, Blasts.MOST_BLOCKS), body);
		return true;
	}
}
