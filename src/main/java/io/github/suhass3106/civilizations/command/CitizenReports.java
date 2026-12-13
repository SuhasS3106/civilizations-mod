package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.citizen.CitizenBodies;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class CitizenReports {
	private CitizenReports() {
	}

	public static String where(CivServer civ, ServerLevel level, Village village, Citizen citizen) {
		if (citizen.dead) {
			return "dead";
		}
		return civ.bodies().body(village.id, citizen.id)
			.map(body -> "at " + position(body.blockPosition()))
			.orElseGet(() -> missing(level, village, citizen));
	}

	private static String missing(ServerLevel level, Village village, Citizen citizen) {
		if (!CitizenBodies.spotLoaded(level, village, citizen)) {
			return "missing, spawn area not loaded";
		}
		return "missing, spawns near " + position(CitizenBodies.spot(level, village, citizen));
	}

	public static String job(Citizen citizen) {
		return citizen.job.name().toLowerCase(Locale.ROOT);
	}

	private static String position(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}
}
