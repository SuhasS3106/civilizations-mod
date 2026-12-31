package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.realm.ClaimActions;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.KingBuildings;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.DepositType;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

final class KingClaims {
	private static final int REACH = Claims.MAX_DISTANCE >> 4;

	private KingClaims() {
	}

	static void tick(ServerLevel level, CivServer civ) {
		int tick = level.getServer().getTickCount();
		for (Kingdom kingdom : List.copyOf(civ.state().kingdoms)) {
			if (kingdom.playerRuled()) {
				continue;
			}
			Villages.byId(civ.state(), kingdom.capitalId)
				.filter(capital -> GrowthService.isTurnOf(capital, tick))
				.ifPresent(capital -> claim(level, civ, kingdom, capital));
		}
	}

	private static void claim(ServerLevel level, CivServer civ, Kingdom kingdom, Village capital) {
		Set<Kind> wanted = DepositType.visible(CivilizationsMod.DEPOSITS.types(), kingdom.era,
			CivilizationsMod.MILITARY.catalog()::era).stream()
			.filter(kind -> KingBuildings.wantsADeposit(civ.state(), kingdom, CivilizationsMod.TOPICS.tree(), kind))
			.collect(Collectors.toSet());
		if (wanted.isEmpty()) {
			return;
		}
		Area area = new Area((capital.centre.x() >> 4) - REACH, (capital.centre.z() >> 4) - REACH, 2 * REACH + 1);
		civ.deposits().in(civ, level, area).stream()
			.filter(deposit -> wanted.contains(deposit.kind()))
			.filter(deposit -> civ.territory().holderReady(civ, level, deposit.key()))
			.sorted(Comparator.comparingDouble(deposit -> centre(level, deposit).horizontalDistance(capital.centre)))
			.filter(deposit -> claim(level, civ, capital, deposit))
			.findFirst()
			.ifPresent(deposit -> {
				capital.log(kingdom.name + " claims " + deposit.key());
				civ.markDirty();
			});
	}

	private static boolean claim(ServerLevel level, CivServer civ, Village capital, Deposit deposit) {
		Pos centre = centre(level, deposit);
		return isLoaded(level, deposit)
			? ClaimActions.claim(level, civ, capital, DepositLand.district(deposit), centre).ok()
			: FarOutposts.claim(level, civ, capital, DepositLand.district(deposit), centre);
	}

	static int farHeight(ServerLevel level, int x, int z) {
		return level.getChunkSource().getGenerator().getFirstOccupiedHeight(x, z,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level, level.getChunkSource().randomState());
	}

	private static boolean isLoaded(ServerLevel level, Deposit deposit) {
		return LoadedLand.isChunkLoaded(level, deposit.chunkX(), deposit.chunkZ());
	}

	private static Pos centre(ServerLevel level, Deposit deposit) {
		int x = (deposit.chunkX() << 4) + 8;
		int z = (deposit.chunkZ() << 4) + 8;
		int y = isLoaded(level, deposit)
			? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)
			: farHeight(level, x, z);
		return new Pos(x, y, z);
	}
}
