package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.PartResult;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

public final class AirFire {
	static final double HIT_AT_NO_DISTANCE = 0.3;
	private static final int PARTS_FOR_AN_ENGINE_HIT = 4;

	private AirFire() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long tick, long ticks) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			if (mayFire(state, craft)) {
				catalog.unit(craft.typeId).stream().flatMap(type -> type.weapons().stream())
					.flatMap(id -> catalog.weapon(id).stream()).filter(weapon -> weapon.aim().atAircraft())
					.forEach(weapon -> fire(state, catalog, craft, weapon, tick, ticks));
			}
		}
	}

	public static Optional<Craft> nearestEnemy(CivWorldState state, int kingdomId, Vec3d from, double reach) {
		return state.military.crafts.stream()
			.filter(craft -> craft.mission != null && craft.mission.manoeuvre().flies())
			.filter(craft -> Wars.atWar(state, kingdomId, craft.kingdomId))
			.filter(craft -> distance(craft, from) <= reach)
			.min(Comparator.comparingDouble((Craft craft) -> distance(craft, from)).thenComparingInt(craft -> craft.id));
	}

	private static double distance(Craft craft, Vec3d from) {
		return craft.motion.position().subtract(from).length();
	}

	private static boolean mayFire(CivWorldState state, Craft craft) {
		return CraftParts.health(craft, CraftParts.WEAPON) > 0 && (craft.isAPost() ? Posts.isManned(state, craft)
			: craft.mission != null && craft.mission.manoeuvre().flies());
	}

	private static void fire(CivWorldState state, MilitaryCatalog catalog, Craft craft, WeaponType weapon, long tick,
			long ticks) {
		SplittableRandom dice = new SplittableRandom(tick * 31 + craft.id);
		long shots = Math.max(1, ticks / weapon.interval());
		for (int shot = 0; shot < shots && take(craft, weapon, false); shot++) {
			Optional<Craft> enemy = nearestEnemy(state, craft.kingdomId, craft.motion.position(), weapon.reach());
			if (enemy.isEmpty()) {
				return;
			}
			take(craft, weapon, true);
			double chance = HIT_AT_NO_DISTANCE * (1 - distance(enemy.get(), craft.motion.position()) / weapon.reach());
			if (dice.nextDouble() < chance) {
				catalog.unit(enemy.get().typeId)
					.ifPresent(type -> hit(state, enemy.get(), type, weapon.damage(), dice));
			}
		}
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
		if (result.outcome() == PartResult.Outcome.DESTROYED || CraftParts.health(craft, CraftParts.ENGINE) <= 0) {
			Wrecks.destroy(state, type, craft, dice::nextBoolean);
		}
	}
}
