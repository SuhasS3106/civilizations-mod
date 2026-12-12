package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageEvents;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class RaidOutcomes {
	private RaidOutcomes() {
	}

	public static void victory(ServerLevel level, BlockPos centre) {
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		CivServer civ = CivServer.get(level.getServer());
		Villages.containing(civ.state(), Positions.toPos(centre), 0)
			.filter(village -> village.status == Village.Status.RULED)
			.ifPresent(village -> {
				VillageEvents.raidDefended(village, civ.config());
				civ.markDirty();
			});
	}
}
