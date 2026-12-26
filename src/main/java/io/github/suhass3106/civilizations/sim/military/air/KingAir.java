package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class KingAir {
	private KingAir() {
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog, long tick) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			Optional<Kingdom> king = Kingdoms.byId(state, craft.kingdomId).filter(kingdom -> !kingdom.playerRuled());
			if (king.isPresent() && craft.mission == null && craft.homeVillageId != null
					&& catalog.unit(craft.typeId).filter(Missions::isAircraft).isPresent()) {
				order(state, catalog, craft, tick);
			}
		}
	}

	public static boolean canSupport(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Battle battle) {
		return state.military.crafts.stream().anyMatch(craft -> craft.kingdomId == kingdomId
			&& (Missions.supports(craft) || Missions.check(state, catalog, craft, Kind.SUPPORT, battle.place) == Missions.Result.GIVEN));
	}

	public static void support(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Battle battle, long tick) {
		List.copyOf(state.military.crafts).stream()
			.filter(craft -> craft.kingdomId == kingdomId && craft.mission == null)
			.forEach(craft -> Missions.support(state, catalog, craft, battle.place, tick));
	}

	private static void order(CivWorldState state, MilitaryCatalog catalog, Craft craft, long tick) {
		Optional<Village> home = Villages.byId(state, craft.homeVillageId);
		Optional<Village> enemy = home.flatMap(village -> nearestEnemyTown(state, craft, Missions.middle(village)));
		if (enemy.isEmpty()) {
			return;
		}
		if (Missions.give(state, catalog, craft, Kind.STRIKE, enemy.get(), tick) != Missions.Result.GIVEN) {
			Missions.give(state, catalog, craft, Kind.INTERCEPT, home.get(), tick);
		}
	}

	private static Optional<Village> nearestEnemyTown(CivWorldState state, Craft craft, Vec3d from) {
		return state.villages.stream()
			.filter(village -> Kingdoms.of(state, village.id)
				.filter(owner -> Wars.atWar(state, craft.kingdomId, owner.id)).isPresent())
			.min(Comparator.comparingDouble((Village village) -> Missions.middle(village).subtract(from).horizontalLength())
				.thenComparingInt(village -> village.id));
	}
}
