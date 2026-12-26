package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.OutpostGround;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.DepositLand;
import io.github.suhass3106.civilizations.sim.world.DepositType;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews.KnownLand;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;

final class LandSurvey {
	private static final int DEPOSIT_SPAN = 2 * DepositLand.RADIUS + 1;

	private LandSurvey() {
	}

	static boolean ready(CivServer civ, ServerLevel overworld, PlayerRef player, Pos pos) {
		boolean known = civ.deposits().isReady(civ, overworld, around(pos));
		int radius = OutpostGround.SEARCH_RADIUS;
		for (int chunkX = (pos.x() - radius) >> 4; chunkX <= (pos.x() + radius) >> 4; chunkX++) {
			for (int chunkZ = (pos.z() - radius) >> 4; chunkZ <= (pos.z() + radius) >> 4; chunkZ++) {
				if (!civ.territory().isCached(chunkX, chunkZ)) {
					civ.territory().at(civ, overworld, chunkX, chunkZ);
					known = false;
				}
			}
		}
		return known && claimAt(civ, overworld, player, pos)
			.map(district -> civ.territory().holderReady(civ, overworld, district.key()))
			.orElse(true);
	}

	static Optional<Territory.District> district(CivServer civ, ServerLevel overworld, Pos pos) {
		return civ.territory().at(civ, overworld, pos.x() >> 4, pos.z() >> 4);
	}

	static Optional<Territory.District> claimAt(CivServer civ, ServerLevel overworld, PlayerRef player, Pos pos) {
		return depositAt(civ, overworld, visibleDeposits(civ, player), pos)
			.or(() -> district(civ, overworld, pos));
	}

	static Optional<Territory.District> campLandAt(CivServer civ, ServerLevel overworld, PlayerRef player, String campId,
			Pos pos) {
		return depositAt(civ, overworld, visibleDeposits(civ, player), pos)
			.filter(deposit -> OutpostNeeds.campFor(deposit.resource()).equals(campId))
			.or(() -> district(civ, overworld, pos));
	}

	static boolean isOn(CivServer civ, ServerLevel overworld, String districtKey, Pos pos) {
		Optional<Territory.District> there = DistrictKey.isDeposit(districtKey)
			? depositAt(civ, overworld, Set.of(Kind.values()), pos)
			: district(civ, overworld, pos);
		return there.filter(district -> district.key().equals(districtKey)).isPresent();
	}

	static Set<Kind> visibleDeposits(CivServer civ, PlayerRef player) {
		return Kingdoms.ruledBy(civ.state(), player)
			.map(kingdom -> DepositType.visible(CivilizationsMod.DEPOSITS.types(), kingdom.era,
				CivilizationsMod.MILITARY.catalog()::era))
			.orElse(Set.of());
	}

	static Optional<KnownLand> resourceLandAt(CivServer civ, ServerLevel overworld, PlayerRef player, Pos pos) {
		if (!ready(civ, overworld, player, pos)) {
			return Optional.empty();
		}
		return claimAt(civ, overworld, player, pos)
			.filter(district -> district.resource() != null)
			.map(district -> new KnownLand(district, civ.territory().holder(civ, overworld, district.key()),
				pos.x(), pos.z()));
	}

	private static Optional<Territory.District> depositAt(CivServer civ, ServerLevel overworld, Set<Kind> kinds,
			Pos pos) {
		if (kinds.isEmpty()) {
			return Optional.empty();
		}
		List<Deposit> near = civ.deposits().in(civ, overworld, around(pos));
		return DepositLand.nearest(near, kinds, pos.x() >> 4, pos.z() >> 4);
	}

	private static Area around(Pos pos) {
		return new Area((pos.x() >> 4) - DepositLand.RADIUS, (pos.z() >> 4) - DepositLand.RADIUS, DEPOSIT_SPAN);
	}
}
