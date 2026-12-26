package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.siege.Posts;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.stream.Stream;

public record ShoreThreats(List<Battery> batteries, List<Defender> soldiers) {
	public static final double NEAR_THE_SHORE = 48;
	public static final double SIGHT = 160;
	private static final double OF_A_BATTERY = 0.6;
	private static final double OF_THE_DEFENDERS = 0.5;

	public record Battery(Vec3d place, double reach) {
		private boolean covers(Vec3d other) {
			return distance(place, other) <= reach;
		}
	}

	public record Defender(Vec3d place, double value) {
	}

	public ShoreThreats {
		batteries = List.copyOf(batteries);
		soldiers = List.copyOf(soldiers);
	}

	public static ShoreThreats known(CivWorldState state, MilitaryCatalog catalog, int kingdomId) {
		List<Battery> batteries = state.military.crafts.stream()
			.filter(craft -> craft.isAPost() && Wars.atWar(state, kingdomId, craft.kingdomId) && Posts.isManned(state, craft))
			.map(craft -> new Battery(craft.motion.position(), reach(catalog, craft)))
			.filter(battery -> battery.reach > 0).toList();
		List<Vec3d> eyes = Stream.concat(
			state.military.armies.stream().filter(army -> army.kingdomId == kingdomId).flatMap(ShoreThreats::middle),
			state.military.crafts.stream().filter(craft -> craft.kingdomId == kingdomId && !craft.crew.isEmpty())
				.map(craft -> craft.motion.position())).toList();
		List<Defender> soldiers = state.military.armies.stream()
			.filter(army -> Wars.atWar(state, kingdomId, army.kingdomId) && !army.isAboard())
			.flatMap(army -> army.squads.stream()).filter(squad -> !squad.inactive && !squad.broken())
			.flatMap(squad -> squad.members.stream()).filter(soldier -> soldier.state == SoldierState.READY)
			.map(soldier -> new Defender(soldier.position, VictoryChance.value(catalog, soldier)))
			.filter(soldier -> eyes.stream().anyMatch(eye -> distance(eye, soldier.place()) <= SIGHT)).toList();
		return new ShoreThreats(batteries, soldiers);
	}

	private static Stream<Vec3d> middle(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList()).stream();
	}

	private static double reach(MilitaryCatalog catalog, Craft post) {
		return catalog.unit(post.typeId).stream().flatMap(type -> type.weapons().stream())
			.flatMap(id -> catalog.weapon(id).stream()).filter(WeaponType::heavy)
			.mapToDouble(WeaponType::reach).max().orElse(0);
	}

	private static double distance(Vec3d first, Vec3d second) {
		return first.subtract(second).horizontalLength();
	}

	public double score(Vec3d ship, Vec3d shore, double strength) {
		boolean covered = batteries.stream().anyMatch(battery -> battery.covers(ship) || battery.covers(shore));
		double defenders = Math.min(1, defenders(shore) / Math.max(1, strength));
		return 1 - (covered ? OF_A_BATTERY : 0) - OF_THE_DEFENDERS * defenders;
	}

	public double chance(Vec3d shore, double strength) {
		return VictoryChance.of(strength, defenders(shore));
	}

	public double defenders(Vec3d shore) {
		return soldiers.stream().filter(soldier -> distance(soldier.place(), shore) <= NEAR_THE_SHORE)
			.mapToDouble(Defender::value).sum();
	}
}
