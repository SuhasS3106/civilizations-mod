package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class SiegeSupply {
	public static final double DISTANCE_THAT_COSTS_ONE_MEAL = 1000;
	public static final double CUT_DISTANCE = 64;
	public static final String CUT = "siege_supply_cut";

	private SiegeSupply() {
	}

	public static void daily(CivWorldState state, SimConfig config, long tick) {
		state.military.records.sieges.values().forEach(siege -> Villages.byId(state, siege.villageId())
			.ifPresent(town -> state.military.armies.stream()
				.filter(army -> army.kingdomId == siege.besiegerId() && !army.garrison)
				.filter(army -> Sieges.isAtTheRing(town, army) && Supply.source(state, army).isEmpty())
				.forEach(army -> feed(state, config, army, town, tick))));
	}

	private static void feed(CivWorldState state, SimConfig config, Army army, Village town, long tick) {
		Optional<Vec3d> camp = place(army);
		Optional<Village> home = home(state, army);
		if (camp.isEmpty() || home.isEmpty()) {
			return;
		}
		long food = foodForADay(army, home.get(), camp.get(), config);
		if (home.get().food < food || isCut(state, army.kingdomId, home.get(), camp.get())) {
			if (army.hungryTicks == 0) {
				tell(state, army, town, tick);
			}
			return;
		}
		home.get().food -= food;
		army.supplyDays = Math.max(army.supplyDays, Supply.CARRIED_DAYS);
		army.hungryTicks = 0;
	}

	static long suppliedDays(CivWorldState state, Army army, Village town, SimConfig config) {
		Optional<Village> home = home(state, army);
		if (home.isEmpty()) {
			return 0;
		}
		Vec3d camp = Sieges.camp(town, place(army).orElse(place(home.get())));
		long food = foodForADay(army, home.get(), camp, config);
		if (home.get().food < food || isCut(state, army.kingdomId, home.get(), camp)) {
			return 0;
		}
		long lost = food + DailyStep.foodConsumption(home.get(), config) - DailyStep.foodProduction(home.get(), config);
		return lost <= 0 ? Sieges.LONGEST : Math.min(Sieges.LONGEST, home.get().food / lost);
	}

	private static long foodForADay(Army army, Village home, Vec3d camp, SimConfig config) {
		double meals = place(home).subtract(camp).horizontalLength() / DISTANCE_THAT_COSTS_ONE_MEAL;
		return Math.max(1, (long) Math.ceil(Sieges.fighters(army) * config.foodPerCitizen() * meals));
	}

	static boolean isCut(CivWorldState state, Army army, Village town) {
		Optional<Village> home = home(state, army);
		Optional<Vec3d> camp = place(army);
		return home.isEmpty() || camp.isEmpty() || isCut(state, army.kingdomId, home.get(), camp.get());
	}

	static Optional<Vec3d> supplyMidpoint(CivWorldState state, Army army) {
		Optional<Village> home = home(state, army);
		Optional<Vec3d> camp = place(army);
		if (home.isEmpty() || camp.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(place(home.get()).lerp(camp.get(), 0.5));
	}

	private static boolean isCut(CivWorldState state, int kingdomId, Village home, Vec3d camp) {
		return Sieges.isClosed(state, home.id) || state.military.armies.stream()
			.filter(army -> !army.garrison && Wars.atWar(state, army.kingdomId, kingdomId) && Sieges.fighters(army) > 0)
			.flatMap(army -> place(army).stream())
			.anyMatch(enemy -> distanceToTheRoute(enemy, place(home), camp) <= CUT_DISTANCE);
	}

	private static double distanceToTheRoute(Vec3d place, Vec3d from, Vec3d to) {
		Vec3d way = to.subtract(from);
		Vec3d walked = place.subtract(from);
		double square = way.x() * way.x() + way.z() * way.z();
		double share = square == 0 ? 0 : Math.clamp((walked.x() * way.x() + walked.z() * way.z()) / square, 0, 1);
		return place.subtract(from.lerp(to, share)).horizontalLength();
	}

	private static Optional<Village> home(CivWorldState state, Army army) {
		return Kingdoms.byId(state, army.kingdomId).flatMap(kingdom -> Villages.byId(state,
			army.homeVillageId != null && kingdom.villageIds.contains(army.homeVillageId)
				? army.homeVillageId : kingdom.capitalId));
	}

	private static Optional<Vec3d> place(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
	}

	private static Vec3d place(Village village) {
		return TownHallClock.hallPlace(village);
	}

	private static void tell(CivWorldState state, Army army, Village town, long tick) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, army.kingdomId);
		kingdom.ifPresent(k -> k.rulers.forEach(ruler ->
			k.pendingNotices.add(new NewsNotice(ruler, tick, CUT, List.of(army.name, town.name)).text())));
	}
}
