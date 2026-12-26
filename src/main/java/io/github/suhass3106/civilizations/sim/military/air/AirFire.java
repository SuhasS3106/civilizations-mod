package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.MissileFlight;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.Predicate;

public final class AirFire {
	static final double HIT_AT_NO_DISTANCE = 0.3;
	private static final int PARTS_FOR_AN_ENGINE_HIT = 4;
	private static final String STOPS_MISSILES = "stops_missiles";
	private static final double STOPS_WITHIN = 96;
	private static final double STRAFE_HIT_CHANCE = 0.25;

	private AirFire() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long tick, long ticks) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			if (mayFire(state, catalog, craft)) {
				catalog.unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
					.flatMap(id -> catalog.weapon(id).stream()).filter(weapon -> weapon.aim().atAircraft())
					.forEach(weapon -> fire(state, catalog, craft, weapon, tick, ticks));
				if (craft.mission != null
						&& (craft.mission.kind() == Mission.Kind.SUPPORT || craft.mission.kind() == Mission.Kind.STRIKE)) {
					catalog.unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
						.flatMap(id -> catalog.weapon(id).stream())
						.filter(weapon -> !weapon.guided() && weapon.damage() > 0)
						.forEach(weapon -> strafeSoldiers(state, craft, weapon, tick, ticks));
				}
			}
		}
	}

	public static Optional<Craft> nearestEnemy(CivWorldState state, int kingdomId, Vec3d from, double reach) {
		return nearestEnemy(state, kingdomId, from, reach, craft -> true);
	}

	private static Optional<Craft> nearestEnemy(CivWorldState state, int kingdomId, Vec3d from, double reach,
			Predicate<Craft> wanted) {
		return state.military.crafts.stream().filter(wanted)
			.filter(craft -> craft.mission != null && craft.mission.manoeuvre().flies())
			.filter(craft -> Wars.atWar(state, kingdomId, craft.kingdomId))
			.filter(craft -> distance(craft, from) <= reach)
			.min(Comparator.comparingDouble((Craft craft) -> distance(craft, from)).thenComparingInt(craft -> craft.id));
	}

	private static double distance(Craft craft, Vec3d from) {
		return craft.motion.position().subtract(from).length();
	}

	private static boolean mayFire(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		if (CraftParts.health(craft, CraftParts.WEAPON) <= 0) {
			return false;
		}
		if (craft.isAPost()) {
			return Posts.isManned(state, craft);
		}
		return craft.mission != null ? craft.mission.manoeuvre().flies() : firesFromTheGround(state, catalog, craft);
	}

	private static boolean firesFromTheGround(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId)
			.filter(type -> type.domain() != UnitType.Domain.AIR && craft.crew.size() >= type.crew().minimum())
			.isPresent() && craft.crew.values().stream().findFirst().flatMap(id -> Armies.squadOf(state, id))
				.flatMap(squad -> Armies.ofSquad(state, squad.id))
				.flatMap(army -> Battles.battleOf(state, army.id)).filter(battle -> !battle.near).isEmpty();
	}

	private static long shots(Craft craft, WeaponType weapon, long tick, long ticks) {
		if (weapon.interval() <= ticks) {
			return ticks / weapon.interval();
		}
		return Math.floorMod(tick + craft.id * ticks, weapon.interval()) < ticks ? 1 : 0;
	}

	private static void strafeSoldiers(CivWorldState state, Craft craft, WeaponType weapon, long tick, long ticks) {
		SplittableRandom dice = new SplittableRandom(tick * 53 + craft.id);
		long shots = shots(craft, weapon, tick, ticks);
		Vec3d from = craft.motion.position();
		for (int shot = 0; shot < shots && take(craft, weapon, false); shot++) {
			Optional<Soldier> target = nearestEnemySoldier(state, craft.kingdomId, from, weapon.reach());
			if (target.isEmpty()) {
				return;
			}
			take(craft, weapon, true);
			if (dice.nextDouble() < STRAFE_HIT_CHANCE) {
				Soldier victim = target.get();
				double lost = weapon.damage() / Math.max(1.0, victim.combat.maxHealth());
				victim.healthPart = Math.max(0, victim.healthPart - lost);
				if (victim.healthPart == 0) {
					Losses.die(state, victim);
				}
			}
		}
	}

	private static Optional<Soldier> nearestEnemySoldier(CivWorldState state, int kingdomId, Vec3d from, double reach) {
		Soldier best = null;
		double bestDist = reach;
		for (Army army : state.military.armies) {
			if (!Wars.atWar(state, kingdomId, army.kingdomId)) {
				continue;
			}
			for (Squad squad : army.squads) {
				if (squad.inactive || squad.broken()) {
					continue;
				}
				for (Soldier soldier : squad.members) {
					if (soldier.state != SoldierState.READY && soldier.state != SoldierState.WOUNDED) {
						continue;
					}
					double dist = soldier.position.subtract(from).horizontalLength();
					if (dist <= bestDist) {
						bestDist = dist;
						best = soldier;
					}
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static void fire(CivWorldState state, MilitaryCatalog catalog, Craft craft, WeaponType weapon, long tick,
			long ticks) {
		SplittableRandom dice = new SplittableRandom(tick * 31 + craft.id);
		long shots = shots(craft, weapon, tick, ticks);
		for (int shot = 0; shot < shots && take(craft, weapon, false); shot++) {
			Optional<Craft> enemy = nearestEnemy(state, craft.kingdomId, craft.motion.position(), weapon.reach(),
				other -> mayAimAt(state, craft, weapon, other));
			if (enemy.isEmpty()) {
				return;
			}
			take(craft, weapon, true);
			if (isAHit(state, catalog, craft, weapon, enemy.get(), dice)) {
				strike(state, catalog, enemy.get(), weapon, dice);
			}
		}
	}

	private static boolean mayAimAt(CivWorldState state, Craft craft, WeaponType weapon, Craft enemy) {
		return !weapon.guided() || !(craft.bodied && enemy.bodied)
			&& (!craft.isAPost() || Radar.isAContact(state, craft.kingdomId, enemy.id));
	}

	private static boolean isAHit(CivWorldState state, MilitaryCatalog catalog, Craft craft, WeaponType weapon,
			Craft enemy, SplittableRandom dice) {
		if (weapon.guided()) {
			return MissileFlight.launch(craft.motion.position(), enemy.motion.position(), weapon.reach(),
				isDecoyed(state, catalog, enemy, dice.nextDouble())).reaches(MissileFlight.straightOn(enemy));
		}
		double far = distance(enemy, craft.motion.position()) / weapon.reach();
		return dice.nextDouble() < HIT_AT_NO_DISTANCE * (1 - far);
	}

	public static boolean isDecoyed(CivWorldState state, MilitaryCatalog catalog, Craft target, double roll) {
		return roll >= chanceOfAMissile(state, catalog, target);
	}

	public static double chanceOfAMissile(CivWorldState state, MilitaryCatalog catalog, Craft target) {
		double decoys = catalog.unit(target.typeId).map(UnitType::decoys).orElse(0.0);
		double stopped = state.military.crafts.stream()
			.filter(craft -> craft.kingdomId == target.kingdomId && !craft.crew.isEmpty()
				&& CraftParts.health(craft, CraftParts.WEAPON) > 0)
			.filter(craft -> distance(craft, target.motion.position()) <= STOPS_WITHIN)
			.mapToDouble(craft -> catalog.unit(craft.typeId)
				.map(type -> type.ai().parameters().getOrDefault(STOPS_MISSILES, 0.0)).orElse(0.0)).max().orElse(0);
		return (1 - decoys) * (1 - stopped);
	}

	public static void strike(CivWorldState state, MilitaryCatalog catalog, Craft enemy, WeaponType weapon,
			SplittableRandom dice) {
		catalog.unit(enemy.typeId).ifPresent(type -> hit(state, enemy, type, weapon.damage(), dice));
	}

	private static boolean take(Craft craft, WeaponType weapon, boolean spend) {
		boolean light = weapon.ammunition().equals(Goods.LIGHT_AMMUNITION);
		int have = light ? craft.lightAmmunition : craft.heavyAmmunition;
		if (have < weapon.ammunitionPerShot()) {
			return false;
		}
		if (spend && light) {
			craft.lightAmmunition -= weapon.ammunitionPerShot();
		} else if (spend) {
			craft.heavyAmmunition -= weapon.ammunitionPerShot();
		}
		return true;
	}

	private static void hit(CivWorldState state, Craft craft, UnitType type, double damage, SplittableRandom dice) {
		boolean engine = type.parts().containsKey(CraftParts.ENGINE) && dice.nextInt(PARTS_FOR_AN_ENGINE_HIT) == 0;
		CraftParts.rest(craft, Integer.MAX_VALUE);
		PartResult result = CraftParts.hit(craft, type, engine ? CraftParts.ENGINE : CraftParts.body(type), "", damage);
		if (result.outcome() != PartResult.Outcome.DESTROYED && Missions.falls(craft, type)) {
			if (!craft.bodied) {
				Missions.fallFrom(state, craft, type);
			}
		} else if (result.outcome() == PartResult.Outcome.DESTROYED
				|| CraftParts.health(craft, CraftParts.ENGINE) <= 0) {
			Wrecks.destroy(state, type, craft, dice::nextBoolean);
		}
	}
}
