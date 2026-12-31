package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class KingAir {
	private static final long LOOKS_AT_THE_SKY = 200;

	private KingAir() {
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog, long tick) {
		if (state.military.wars.isEmpty()) {
			return;
		}
		for (Kingdom king : state.kingdoms) {
			if (king.playerRuled()) {
				continue;
			}
			List<Craft> free = free(state, catalog, king);
			sendTheFighters(state, catalog, free.stream().filter(craft -> isAFighter(catalog, craft)).toList(), tick);
			if (patrols(state, king).isEmpty()) {
				bomb(state, catalog, free, tick);
			}
		}
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long tick, long ticks) {
		if (state.military.wars.isEmpty() || Math.floorMod(tick, LOOKS_AT_THE_SKY) >= ticks) {
			return;
		}
		for (Kingdom king : state.kingdoms) {
			if (!king.playerRuled() && patrols(state, king).stream().anyMatch(patrol -> hasWonTheAir(state, patrol))) {
				bomb(state, catalog, free(state, catalog, king), tick);
			}
		}
	}

	private static final String AIR_STRIKE_FIRST = "air_strike_first";

	public static boolean canSupport(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Battle battle) {
		return state.military.crafts.stream().anyMatch(craft -> craft.kingdomId == kingdomId
			&& (Missions.supports(craft) || Missions.check(state, catalog, craft, Kind.SUPPORT, battle.place) == Missions.Result.GIVEN));
	}

	public static void support(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Battle battle, long tick) {
		List.copyOf(state.military.crafts).stream()
			.filter(craft -> craft.kingdomId == kingdomId && craft.mission == null)
			.forEach(craft -> Missions.support(state, catalog, craft, battle.place, tick));
	}

	private static List<Craft> free(CivWorldState state, MilitaryCatalog catalog, Kingdom king) {
		return state.military.crafts.stream()
			.filter(craft -> craft.kingdomId == king.id && craft.mission == null && (craft.homeVillageId != null || craft.homeShipId != null))
			.filter(craft -> catalog.unit(craft.typeId).filter(Missions::isAircraft).isPresent())
			.sorted(Comparator.comparingInt(craft -> craft.id)).toList();
	}

	private static boolean isAFighter(MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId).filter(type -> Missions.canDo(catalog, type, Kind.PATROL)).isPresent();
	}

	private static List<Craft> patrols(CivWorldState state, Kingdom king) {
		return state.military.crafts.stream().filter(craft -> craft.kingdomId == king.id && craft.mission != null
			&& craft.mission.kind() == Kind.PATROL).toList();
	}

	private static boolean hasWonTheAir(CivWorldState state, Craft patrol) {
		Vec3d place = patrol.motion.position();
		return patrol.mission.manoeuvre().goesOut()
			&& Villages.byId(state, patrol.mission.townId()).map(town -> town.centre.middle())
				.filter(town -> town.horizontalDistance(place) <= Missions.SEES).isPresent()
			&& AirFire.nearestEnemy(state, patrol.kingdomId, place, Missions.SEES).isEmpty();
	}

	private static void sendTheFighters(CivWorldState state, MilitaryCatalog catalog, List<Craft> fighters, long tick) {
		boolean staysAtHome = false;
		for (Craft fighter : fighters) {
			Optional<Village> enemy = nearestEnemyTown(state, fighter);
			boolean attacks = !staysAtHome && enemy.isPresent()
				&& Missions.give(state, catalog, fighter, Kind.PATROL, enemy.get(), tick) == Missions.Result.GIVEN;
			if (!attacks && enemy.isPresent() && fighter.homeVillageId != null) {
				Villages.byId(state, fighter.homeVillageId).ifPresent(home ->
					Missions.give(state, catalog, fighter, Kind.INTERCEPT, home, tick));
			}
			staysAtHome = !staysAtHome;
		}
	}

	private static void bomb(CivWorldState state, MilitaryCatalog catalog, List<Craft> aircraft, long tick) {
		aircraft.stream().filter(craft -> craft.mission == null).forEach(craft -> nearestEnemyTown(state, craft)
			.ifPresent(town -> Missions.strike(state, catalog, craft, town, aim(state, craft, town), tick)));
	}

	private static Vec3d aim(CivWorldState state, Craft craft, Village town) {
		boolean first = Kingdoms.byId(state, craft.kingdomId)
			.filter(king -> Research.has(state, king, AIR_STRIKE_FIRST)).isPresent();
		return town.buildings.stream().filter(building -> first && isForTheAir(town, building))
			.filter(building -> StructureHealth.stage(state, StructureId.building(town.id, building.id())) == Stage.WHOLE)
			.min(Comparator.comparing((Building building) -> works(town, building).radarRange() <= 0)
				.thenComparingInt(Building::id))
			.map(building -> new Vec3d(building.origin().x(), building.origin().y(), building.origin().z()))
			.orElse(town.centre.middle());
	}

	private static boolean isForTheAir(Village town, Building building) {
		return works(town, building).radarRange() > 0 || works(town, building).runway().isPresent();
	}

	private static Works works(Village town, Building building) {
		return town.buildingEffects.getOrDefault(building.id(), Effects.NONE).works();
	}

	private static Optional<Village> nearestEnemyTown(CivWorldState state, Craft craft) {
		Optional<Vec3d> origin = craft.homeVillageId != null
			? Villages.byId(state, craft.homeVillageId).map(town -> town.centre.middle())
			: Optional.of(craft.motion.position());
		return origin.flatMap(from -> state.villages.stream()
			.filter(village -> Kingdoms.of(state, village.id)
				.filter(owner -> Wars.atWar(state, craft.kingdomId, owner.id)).isPresent())
			.min(Comparator.comparingDouble((Village village) -> village.centre.middle().horizontalDistance(from))
				.thenComparingInt(village -> village.id)));
	}
}
