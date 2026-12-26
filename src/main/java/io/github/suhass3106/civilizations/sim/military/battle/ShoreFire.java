package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class ShoreFire {
	private static final long SEED = 0xB0A7;
	private static final int BULLETS_OF_A_SHELL = 4;

	private record Defender(Squad squad, Soldier soldier) {
	}

	private ShoreFire() {
	}

	public static boolean canFire(CivWorldState state, BattleRules rules, Army army) {
		return Voyages.ships(state, rules.catalog(), army).stream()
			.anyMatch(ship -> SeaBattles.isArmed(state, rules.catalog(), ship));
	}

	public static void step(CivWorldState state, BattleRules rules, Army army, Vec3d shore, double radius, long tick) {
		for (Craft ship : Voyages.ships(state, rules.catalog(), army)) {
			if (!ship.bodied && SeaBattles.isArmed(state, rules.catalog(), ship)) {
				fire(state, rules, ship, shore, radius, tick);
			}
		}
	}

	private static void fire(CivWorldState state, BattleRules rules, Craft ship, Vec3d shore, double radius, long tick) {
		Dice dice = Dice.ofCraft(SEED, tick, ship.id);
		for (WeaponType gun : SeaBattles.guns(rules.catalog(), ship).toList()) {
			int interval = gun.meanInterval();
			for (int at = (int) Math.floorMod(-(tick + ship.id), (long) interval); at < FarBattle.STEP_TICKS
					&& ship.heavyAmmunition >= gun.ammunitionPerShot(); at += interval) {
				List<Defender> defenders = defenders(state, ship, gun, shore, radius);
				if (defenders.isEmpty()) {
					return;
				}
				ship.heavyAmmunition -= gun.ammunitionPerShot();
				SeaSight.showAfterAShot(state, ship);
				shoot(state, rules, ship, gun, defenders, dice, tick, at);
			}
		}
	}

	private static List<Defender> defenders(CivWorldState state, Craft ship, WeaponType gun, Vec3d shore, double radius) {
		return state.military.armies.stream()
			.filter(army -> !army.isAboard() && Wars.atWar(state, ship.kingdomId, army.kingdomId))
			.flatMap(army -> army.squads.stream())
			.flatMap(squad -> squad.members.stream().filter(soldier -> soldier.state == SoldierState.READY)
				.map(soldier -> new Defender(squad, soldier)))
			.filter(defender -> distance(defender.soldier.position, shore) <= radius
				&& distance(defender.soldier.position, ship.motion.position()) <= gun.reach())
			.toList();
	}

	private static void shoot(CivWorldState state, BattleRules rules, Craft ship, WeaponType gun,
			List<Defender> defenders, Dice dice, long tick, int at) {
		int first = dice.index(defenders.size());
		Suppression.near(defenders.get(first).squad, BULLETS_OF_A_SHELL, tick);
		Calibration.Values values = rules.calibration().of(gun.weaponClass(), Ground.OPEN);
		double away = distance(defenders.get(first).soldier.position, ship.motion.position());
		if (!dice.chance(values.hitChanceAt(away, gun.hitDistances()))) {
			return;
		}
		int bodies = Math.clamp(Math.round(values.blastCount()), 1, defenders.size());
		for (int i = 0; i < bodies; i++) {
			hit(state, rules, gun, defenders.get((first + i) % defenders.size()), dice, at);
		}
	}

	private static void hit(CivWorldState state, BattleRules rules, WeaponType gun, Defender defender, Dice dice, int at) {
		Soldier soldier = defender.soldier;
		if (soldier.combat == CombatValues.UNARMED) {
			soldier.combat = rules.catalog().combat(soldier.unitId);
		}
		Fighter fighter = Fighter.soldier(defender.squad, soldier, dice, Optional.empty());
		fighter.take(new Hit(gun.damage(), true, at), false);
		if (fighter.diedAt != Fighter.ALIVE) {
			Losses.die(state, soldier);
		}
	}

	private static double distance(Vec3d first, Vec3d second) {
		return first.subtract(second).horizontalLength();
	}
}
