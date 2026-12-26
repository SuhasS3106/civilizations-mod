package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.battle.ShoreFire;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing.Phase;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public final class Landings {
	public static final String NO_BEACH = "no_beach";
	public static final String CANNOT_START = "landing_cannot_start";
	public static final long LONGEST_BOMBARDMENT = 1200;
	public static final long VEHICLES_LATER = 200;
	static final double LOST = 0.3;
	private static final long ASK_FOR_A_ROUTE = 1200;
	private static final double AT_HOME = 32;
	private static final double RALLIED = 50;

	private Landings() {
	}

	public static boolean isBusy(Army army) {
		return army.landing != null && army.landing.phase() != Phase.CAMP;
	}

	public static Optional<String> begin(CivWorldState state, MilitaryCatalog catalog, int armyId,
			Optional<Landing> plan) {
		Optional<Army> army = Armies.byId(state, armyId);
		Optional<String> refusal = army.isEmpty() ? Optional.of(CANNOT_START) : begin(state, catalog, army.get(), plan);
		refusal.ifPresent(reason -> army.ifPresent(a ->
			a.squads.forEach(squad -> squad.report = SquadReport.cannot(reason))));
		return refusal;
	}

	private static Optional<String> begin(CivWorldState state, MilitaryCatalog catalog, Army army,
			Optional<Landing> plan) {
		return switch (Voyages.prepare(state, catalog, army)) {
			case Voyages.Refused refused -> Optional.of(refused.reasonKey());
			case Voyages.Ready ready when plan.isEmpty() -> Optional.of(NO_BEACH);
			case Voyages.Ready ready -> {
				boolean starts = Voyages.board(state, catalog, army, ready.ships())
					&& Marches.start(state, army.id, plan.get().wayThere(), Order.Giver.king(army.kingdomId));
				if (starts) {
					army.landing = plan.get();
				}
				yield starts ? Optional.empty() : Optional.of(CANNOT_START);
			}
		};
	}

	public static void step(CivWorldState state, BattleRules rules, RoutePlanner routes, long tick, long ticks) {
		for (Army army : state.military.armies) {
			if (army.landing == null) {
				continue;
			}
			step(state, rules, routes, army, tick, ticks);
			boolean waits = army.landing != null && army.landing.phase() == Phase.UNLOAD;
			army.squads.forEach(squad -> squad.aboard = waits && isAVehicle(state, rules.catalog(), squad));
			if (waits) {
				army.squads.stream().filter(squad -> squad.aboard).flatMap(squad -> squad.members.stream())
					.forEach(soldier -> soldier.position = army.landing.beach().ship());
			}
		}
	}

	private static boolean isAVehicle(CivWorldState state, MilitaryCatalog catalog, Squad squad) {
		return squad.crafts.stream().flatMap(id -> Crew.craft(state, id).stream())
			.flatMap(craft -> catalog.unit(craft.typeId).stream()).anyMatch(type -> !Voyages.isShip(type));
	}

	private static void step(CivWorldState state, BattleRules rules, RoutePlanner routes, Army army, long tick,
			long ticks) {
		Landing landing = army.landing;
		boolean fights = Battles.battleOf(state, army.id).isPresent();
		if (landing.phase() == Phase.BACK) {
			goBack(state, routes, army, tick, ticks);
		} else if (landing.isAshore() && ownsTheTown(state, army)) {
			army.landing = null;
		} else if (!fights && !isStillWanted(state, army)) {
			giveUp(state, rules.catalog(), routes, army, tick);
		} else {
			switch (landing.phase()) {
				case SCOUT -> scout(state, rules, routes, army, tick);
				case BOMBARD -> bombard(state, rules, routes, army, tick);
				case LAND -> {
					if (!army.isAboard()) {
						army.landing = landing.with(Phase.UNLOAD, tick);
						army.supplyDays += Landing.STORES_OF_THE_SHIPS;
					}
				}
				case UNLOAD, CAMP -> holdTheBeach(state, rules, routes, army, fights, tick);
				default -> { }
			}
		}
	}

	private static boolean ownsTheTown(CivWorldState state, Army army) {
		return Kingdoms.of(state, army.landing.villageId()).filter(owner -> owner.id == army.kingdomId).isPresent();
	}

	private static boolean isStillWanted(CivWorldState state, Army army) {
		return Kingdoms.of(state, army.landing.villageId())
			.filter(owner -> Wars.atWar(state, army.kingdomId, owner.id)).isPresent();
	}

	private static void scout(CivWorldState state, BattleRules rules, RoutePlanner routes, Army army, long tick) {
		if (army.march == null) {
			army.landing = null;
			return;
		}
		if (!army.march.isOffTheBeach() || SeaBattles.isFighting(state, rules.catalog(), army)) {
			return;
		}
		if (isLost(state, rules.catalog(), army)) {
			leaveTheBeach(state, rules.catalog(), routes, army, tick);
		} else {
			army.landing = army.landing.with(Phase.BOMBARD, tick);
		}
	}

	private static void bombard(CivWorldState state, BattleRules rules, RoutePlanner routes, Army army, long tick) {
		Vec3d shore = army.landing.beach().shore();
		boolean seesDefenders = ShoreThreats.known(state, rules.catalog(), army.kingdomId).defenders(shore) > 0;
		if (seesDefenders && ShoreFire.canFire(state, rules, army)
				&& tick - army.landing.sinceTick() < LONGEST_BOMBARDMENT) {
			ShoreFire.step(state, rules, army, shore, ShoreThreats.NEAR_THE_SHORE, tick);
		} else if (isLost(state, rules.catalog(), army)) {
			leaveTheBeach(state, rules.catalog(), routes, army, tick);
		} else {
			army.landing = army.landing.with(Phase.LAND, tick);
		}
	}

	private static void holdTheBeach(CivWorldState state, BattleRules rules, RoutePlanner routes, Army army,
			boolean fights, long tick) {
		Landing landing = army.landing;
		boolean isInCamp = landing.phase() == Phase.CAMP;
		if (!isInCamp && tick - landing.sinceTick() >= VEHICLES_LATER) {
			army.squads.stream().filter(squad -> squad.aboard).flatMap(squad -> squad.members.stream())
				.forEach(soldier -> soldier.position = landing.beach().shore());
			army.landing = landing.with(Phase.CAMP, tick);
		}
		if (fights) {
			return;
		}
		if (army.squads.stream().noneMatch(Landings::isAble)) {
			leaveTheBeach(state, rules.catalog(), routes, army, tick);
		} else if (isInCamp && army.hungryTicks > 0) {
			giveUp(state, rules.catalog(), routes, army, tick);
		}
	}

	private static boolean isAble(Squad squad) {
		return VictoryChance.canFight(squad) && !squad.order.type().equals(Order.RETREAT);
	}

	private static boolean isLost(CivWorldState state, MilitaryCatalog catalog, Army army) {
		Vec3d shore = army.landing.beach().shore();
		return ShoreThreats.known(state, catalog, army.kingdomId).chance(shore, VictoryChance.strength(state, catalog, army)) < LOST;
	}

	private static void leaveTheBeach(CivWorldState state, MilitaryCatalog catalog, RoutePlanner routes, Army army,
			long tick) {
		Optional<Landing> next = army.landing.nextBeach(tick);
		if (next.isEmpty() || Voyages.ships(state, catalog, army).isEmpty()) {
			giveUp(state, catalog, routes, army, tick);
			return;
		}
		place(army).ifPresent(from -> {
			army.landing = next.get();
			rally(army);
			Marches.sail(state, army, next.get().wayFromTheLastBeach(from));
		});
	}

	private static void rally(Army army) {
		for (Squad squad : army.squads) {
			squad.morale = Math.max(squad.morale, RALLIED);
			squad.members.stream().filter(soldier -> soldier.state == SoldierState.BROKEN)
				.forEach(soldier -> soldier.state = SoldierState.READY);
		}
	}

	private static void giveUp(CivWorldState state, MilitaryCatalog catalog, RoutePlanner routes, Army army, long tick) {
		boolean isAtHome = army.landing.phase() == Phase.SCOUT && !army.isAboard();
		if (isAtHome || Voyages.ships(state, catalog, army).isEmpty()) {
			if (!army.isAboard()) {
				Marches.stop(army);
			}
			army.landing = null;
			return;
		}
		boolean isAtSea = army.isAboard();
		army.landing = army.landing.with(Phase.BACK, tick);
		rally(army);
		if (isAtSea) {
			Marches.sail(state, army, army.landing.wayHome(army.march.place(army.march.done())));
		} else {
			army.march = null;
			askForTheWayBack(state, routes, army);
		}
	}

	private static void goBack(CivWorldState state, RoutePlanner routes, Army army, long tick, long ticks) {
		if (army.march != null || Battles.battleOf(state, army.id).isPresent()) {
			return;
		}
		if (place(army).filter(place -> distance(place, army.landing.walk().start()) > AT_HOME).isEmpty()) {
			army.landing = null;
		} else if ((tick - army.landing.sinceTick()) % ASK_FOR_A_ROUTE < ticks) {
			askForTheWayBack(state, routes, army);
		}
	}

	private static void askForTheWayBack(CivWorldState state, RoutePlanner routes, Army army) {
		int id = army.id;
		place(army).ifPresent(from -> routes.plan(state, army, from, army.landing.beach().shore(), march ->
			Armies.byId(state, id).filter(now -> now.landing != null && now.landing.phase() == Phase.BACK)
				.filter(now -> now.march == null && Battles.battleOf(state, id).isEmpty())
				.ifPresent(now -> Marches.sail(state, now, now.landing.wayToTheShips(march)))));
	}

	private static Optional<Vec3d> place(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
	}

	private static double distance(Vec3d first, Vec3d second) {
		return first.subtract(second).horizontalLength();
	}
}
