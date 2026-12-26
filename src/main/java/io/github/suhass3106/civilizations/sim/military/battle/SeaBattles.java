package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.DiveMovement;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.stream.Stream;

public final class SeaBattles {
	private static final long SEED = 0x5EA;
	private static final int TURN_TICKS = 144;
	public static final double COAST_SWIM_RANGE = 48;
	public static final double FAR_COAST_LIMIT = 200;
	public static final double RESCUE_RANGE = 48;
	public static final double COAST_SURVIVE_CHANCE = 0.5;
	public static final double FAR_SURVIVE_CHANCE = 0.1;

	private SeaBattles() {
	}

	public static void step(CivWorldState state, BattleRules rules, long step) {
		if (state.military.wars.isEmpty()) {
			return;
		}
		for (Craft craft : List.copyOf(state.military.crafts)) {
			if (state.military.crafts.contains(craft) && !craft.steered && isArmed(state, rules.catalog(), craft)) {
				enemyOf(state, rules.catalog(), craft).filter(enemy -> !(craft.bodied && enemy.bodied))
					.ifPresent(enemy -> fire(state, rules, craft, enemy, step));
			}
		}
	}

	public static double reach(MilitaryCatalog catalog, Craft craft) {
		return guns(catalog, craft).mapToDouble(WeaponType::reach).max().orElse(0);
	}

	public static Optional<Craft> enemyOf(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		double reach = reach(catalog, craft);
		return state.military.crafts.stream()
			.filter(other -> Wars.atWar(state, craft.kingdomId, other.kingdomId) && distance(craft, other) <= reach)
			.filter(other -> isShip(catalog, other) ? !other.crew.isEmpty()
				: isShip(catalog, craft) && other.isAPost() && Posts.isManned(state, other))
			.filter(other -> SeaSight.sees(state, catalog, craft.kingdomId, other))
			.filter(other -> !DiveMovement.isSubmerged(state, catalog, other)
				|| guns(catalog, craft).anyMatch(DiveMovement::canHitSubmerged))
			.min(Comparator.comparing((Craft other) -> !isArmed(state, catalog, other))
				.thenComparingDouble(other -> distance(craft, other)).thenComparingInt(other -> other.id));
	}

	public static boolean isFighting(CivWorldState state, MilitaryCatalog catalog, Army army) {
		return !state.military.wars.isEmpty() && Voyages.ships(state, catalog, army).stream()
			.anyMatch(ship -> isArmed(state, catalog, ship)
				&& enemyOf(state, catalog, ship).filter(enemy -> isArmed(state, catalog, enemy)).isPresent());
	}

	public static void sink(CivWorldState state, MilitaryCatalog catalog, Craft ship, BooleanSupplier survives) {
		UnitType type = catalog.unit(ship.typeId).orElseThrow();
		if (Voyages.isShip(type)) {
			state.military.armies.stream().filter(Army::isAboard).filter(army -> carries(army, ship)).findFirst()
				.ifPresent(army -> losePassengers(state, catalog, army, ship, survives));
		}
		Wrecks.destroy(state, type, ship, survives);
	}

	public static void sink(CivWorldState state, MilitaryCatalog catalog, Craft ship, Optional<Vec3d> nearestCoast,
			DoubleSupplier roll) {
		UnitType type = catalog.unit(ship.typeId).orElseThrow();
		double coastDist = nearestCoast.map(c -> c.subtract(ship.motion.position()).horizontalLength())
			.orElse(Double.POSITIVE_INFINITY);
		if (Voyages.isShip(type)) {
			state.military.armies.stream().filter(Army::isAboard).filter(army -> carries(army, ship)).findFirst()
				.ifPresent(army -> sinkPassengers(state, catalog, army, ship, nearestCoast, coastDist, roll));
		}
		Wrecks.destroy(state, type, ship, () -> coastDist <= FAR_COAST_LIMIT && roll.getAsDouble() < (coastDist <= COAST_SWIM_RANGE ? COAST_SURVIVE_CHANCE : FAR_SURVIVE_CHANCE));
	}

	private static void sinkPassengers(CivWorldState state, MilitaryCatalog catalog, Army army, Craft ship,
			Optional<Vec3d> nearestCoast, double coastDist, DoubleSupplier roll) {
		List<Craft> fleet = Voyages.ships(state, catalog, army);
		int place = fleet.indexOf(ship);
		List<Craft> rescuers = fleet.stream()
			.filter(other -> other.id != ship.id && distance(ship, other) <= RESCUE_RANGE)
			.toList();
		int freeSeats = rescuers.stream()
			.mapToInt(other -> catalog.unit(other.typeId)
				.map(u -> (int) Math.round(u.ai().parameters().getOrDefault("carries", 0.0))).orElse(0))
			.sum();
		double surviveChance = coastDist <= COAST_SWIM_RANGE ? COAST_SURVIVE_CHANCE : FAR_SURVIVE_CHANCE;
		for (Squad squad : List.copyOf(army.squads)) {
			List<Soldier> passengers = squad.members.stream()
				.filter(soldier -> Voyages.shipOf(fleet, squad, soldier) == place)
				.filter(soldier -> !ship.crew.containsValue(soldier.id)).toList();
			for (Soldier soldier : passengers) {
				if (coastDist > FAR_COAST_LIMIT && freeSeats <= 0) {
					Losses.die(state, soldier);
					continue;
				}
				if (roll.getAsDouble() < surviveChance) {
					if (freeSeats > 0) {
						freeSeats--;
						soldier.position = rescuers.getFirst().motion.position();
					} else if (nearestCoast.isPresent() && coastDist <= FAR_COAST_LIMIT) {
						soldier.position = nearestCoast.get();
					} else {
						Losses.die(state, soldier);
					}
				} else {
					Losses.die(state, soldier);
				}
			}
			List<Craft> cargo = state.military.crafts.stream().filter(craft -> !isShip(catalog, craft)
				&& squad.crafts.contains(craft.id) && Math.floorMod(squad.id, fleet.size()) == place).toList();
			cargo.forEach(craft -> squad.crafts.remove(Integer.valueOf(craft.id)));
			state.military.crafts.removeAll(cargo);
		}
	}

	private static void losePassengers(CivWorldState state, MilitaryCatalog catalog, Army army, Craft ship,
			BooleanSupplier survives) {
		List<Craft> fleet = Voyages.ships(state, catalog, army);
		int place = fleet.indexOf(ship);
		for (Squad squad : List.copyOf(army.squads)) {
			List<Soldier> passengers = squad.members.stream()
				.filter(soldier -> Voyages.shipOf(fleet, squad, soldier) == place)
				.filter(soldier -> !ship.crew.containsValue(soldier.id)).toList();
			passengers.stream().filter(soldier -> !survives.getAsBoolean())
				.forEach(soldier -> Losses.die(state, soldier));
			List<Craft> cargo = state.military.crafts.stream().filter(craft -> !isShip(catalog, craft)
				&& squad.crafts.contains(craft.id) && Math.floorMod(squad.id, fleet.size()) == place).toList();
			cargo.forEach(craft -> squad.crafts.remove(Integer.valueOf(craft.id)));
			state.military.crafts.removeAll(cargo);
		}
	}

	private static boolean carries(Army army, Craft ship) {
		return army.squads.stream().anyMatch(squad -> squad.crafts.contains(ship.id));
	}

	private static boolean isShip(MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId).filter(Voyages::isShip).isPresent();
	}

	public static boolean isArmed(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		return guns(catalog, craft).findAny().isPresent() && CraftParts.health(craft, CraftParts.WEAPON) > 0
			&& (craft.isAPost() ? Posts.isManned(state, craft) : isShip(catalog, craft)
				&& craft.crew.size() >= catalog.unit(craft.typeId).orElseThrow().crew().minimum());
	}

	static Stream<WeaponType> guns(MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
			.flatMap(id -> catalog.weapon(id).stream())
			.filter(weapon -> weapon.heavy() && craft.heavyAmmunition >= weapon.ammunitionPerShot());
	}

	static int interval(WeaponType gun) {
		int reload = gun.meanInterval();
		return gun.aim().fromTheSides() ? Math.min(reload, Math.max(Math.ceilDiv(reload, 2), TURN_TICKS)) : reload;
	}

	private static boolean mayFollow(CivWorldState state, Craft craft, WeaponType gun, Craft enemy) {
		return !gun.guided() || !craft.isAPost() || Radar.isAContact(state, craft.kingdomId, enemy.id);
	}

	private static double distance(Craft from, Craft to) {
		return to.motion.position().subtract(from.motion.position()).horizontalLength();
	}

	private static void fire(CivWorldState state, BattleRules rules, Craft craft, Craft enemy, long step) {
		UnitType target = rules.catalog().unit(enemy.typeId).orElseThrow();
		double distance = distance(craft, enemy);
		Dice dice = Dice.ofCraft(SEED + state.lastTick, step, craft.id);
		for (WeaponType gun : guns(rules.catalog(), craft)
				.filter(gun -> distance <= gun.reach() && mayFollow(state, craft, gun, enemy)).toList()) {
			int interval = interval(gun);
			long clock = step * FarBattle.STEP_TICKS + craft.id;
			for (int tick = (int) Math.floorMod(-clock, (long) interval); tick < FarBattle.STEP_TICKS
					&& craft.heavyAmmunition >= gun.ammunitionPerShot(); tick += interval) {
				craft.heavyAmmunition -= gun.ammunitionPerShot();
				SeaSight.showAfterAShot(state, craft);
				double expected = gun.guided() ? AirFire.chanceOfAMissile(state, rules.catalog(), enemy)
					: gun.aim().seaHits() * rules.calibration().of(gun.weaponClass(), Ground.OPEN)
						.hitChanceAt(distance, gun.hitDistances());
				if (isSunk(enemy, target, gun, hits(expected, dice.roll()), tick, dice)) {
					sink(state, rules.catalog(), enemy, () -> dice.chance(Wrecks.CREW_LIVES));
					return;
				}
			}
		}
	}

	static int hits(double expected, double roll) {
		int sure = (int) expected;
		return roll < expected - sure ? sure + 1 : sure;
	}

	private static boolean isSunk(Craft enemy, UnitType target, WeaponType gun, int hits, int tick, Dice dice) {
		Fighter hull = Fighter.craft(null, enemy, target, dice);
		for (int hit = 0; hit < hits && hull.diedAt == Fighter.ALIVE; hit++) {
			hull.takeOnAPart(gun.damage(), tick, dice.roll());
		}
		return hull.diedAt != Fighter.ALIVE;
	}
}
