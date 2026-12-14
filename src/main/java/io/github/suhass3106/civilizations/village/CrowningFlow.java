package io.github.suhass3106.civilizations.village;

import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.construction.LegacyScan;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.sim.reputation.Crowning;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class CrowningFlow {
	private CrowningFlow() {
	}

	public static Either<String, String> annex(ServerLevel level, ServerPlayer player, Village village) {
		CivServer civ = CivServer.get(level.getServer());
		List<VillagerConversion.Pending> pending = VillagerConversion.prepare(level, village, civ.config(),
			civ.discoveryRadius());
		try {
			Crowning.annex(civ.state(), village, new PlayerRef(player.getUUID()),
				pending.stream().map(VillagerConversion.Pending::record).toList(), civ.config());
		} catch (IllegalStateException refused) {
			return Either.left(refused.getMessage());
		}
		VillagerConversion.replace(level, village, pending);
		civ.simulation().registerLegacy(village, LegacyScan.pieces(level, village, civ));
		Homes.assign(village);
		civ.markDirty();
		return Either.right("annexed " + village.name + " (" + village.citizens.size() + " citizens, "
			+ village.buildings.size() + " buildings)");
	}

	public static Either<String, String> crown(ServerLevel level, ServerPlayer player, Village village,
			boolean skipEligibility) {
		CivServer civ = CivServer.get(level.getServer());
		PlayerRef ruler = new PlayerRef(player.getUUID());
		List<VillagerConversion.Pending> pending = VillagerConversion.prepare(level, village, civ.config(),
			civ.discoveryRadius());
		List<Citizen> records = pending.stream()
			.map(VillagerConversion.Pending::record).toList();
		try {
			if (skipEligibility) {
				DebugActions.crown(civ.state(), village, ruler, records, civ.config());
			} else {
				Crowning.crown(civ.state(), village, ruler, records, civ.config());
			}
		} catch (IllegalStateException refused) {
			return Either.left(refused.getMessage());
		}
		VillagerConversion.replace(level, village, pending);
		civ.simulation().registerLegacy(village, LegacyScan.pieces(level, village, civ));
		Homes.assign(village);
		civ.markDirty();
		return Either.right("crowned ruler of " + village.name + " (" + village.citizens.size() + " citizens, "
			+ village.buildings.size() + " buildings)");
	}
}
