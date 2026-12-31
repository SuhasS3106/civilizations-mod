package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.air.KingAir;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record BattlefieldView(List<Squad> friends, List<Squad> enemies, Optional<Battle> battle, MilitaryCatalog catalog,
		Sky sky, List<Craft> guns, double chance) {
	public record Sky(boolean own, boolean enemy) {
	}

	private static final double ARCHERS_WITHOUT_PROTECTION = 0.5;

	public BattlefieldView {
		friends = List.copyOf(friends);
		enemies = List.copyOf(enemies);
		guns = List.copyOf(guns);
	}

	public static BattlefieldView of(CivWorldState state, Army army, MilitaryCatalog catalog) {
		Optional<Battle> battle = Battles.battleOf(state, army.id);
		List<Squad> enemies = battle.stream().flatMap(b -> b.sides.stream())
			.filter(side -> !side.armyIds().contains(army.id))
			.flatMap(side -> state.military.armies.stream().filter(other -> side.armyIds().contains(other.id))
				.flatMap(other -> other.squads.stream()).filter(squad -> !side.reserveSquadIds().contains(squad.id)))
			.filter(squad -> !squad.members.isEmpty() && !squad.broken())
			.toList();
		Set<Integer> crafts = army.squads.stream().flatMap(squad -> squad.crafts.stream()).collect(Collectors.toSet());
		List<Craft> guns = crafts.isEmpty() ? List.of()
			: state.military.crafts.stream().filter(craft -> crafts.contains(craft.id)).toList();
		return new BattlefieldView(army.squads, enemies, battle, catalog, sky(state, army, battle, catalog), guns,
			VictoryChance.of(VictoryChance.strength(state, catalog, army),
				VictoryChance.strength(state, catalog, enemies, craft -> SeaSight.sees(state, catalog, army.kingdomId, craft))));
	}

	private static Sky sky(CivWorldState state, Army army, Optional<Battle> battle, MilitaryCatalog catalog) {
		if (battle.isEmpty()) {
			return new Sky(false, false);
		}
		return new Sky(KingAir.canSupport(state, catalog, army.kingdomId, battle.get()),
			AirFire.nearestEnemy(state, army.kingdomId, battle.get().place, Missions.ALARM).isPresent());
	}

	boolean has(String capability, Set<String> wanted) {
		if (capability.equals(Groups.AIRCRAFT)) {
			return sky.own();
		}
		List<Squad> able = friends.stream().filter(squad -> !squad.members.isEmpty() && !squad.broken()).toList();
		return Groups.divide(able, wanted, catalog).containsValue(capability);
	}

	double suppressedEnemies(long tick) {
		return enemies.isEmpty() ? 1 : (double) enemies.stream()
			.filter(enemy -> Suppression.of(enemy, tick) >= Suppression.LOOKS_FOR_COVER).count() / enemies.size();
	}

	boolean gunsAreEmpty() {
		return guns.stream().allMatch(craft -> craft.heavyAmmunition <= 0);
	}

	public static Vec3d place(Squad squad) {
		return Armies.middle(squad.members).orElse(Vec3d.ZERO);
	}

	public Optional<Squad> nearest(Vec3d place) {
		return enemies.stream()
			.min(Comparator.comparingDouble(enemy -> place(enemy).horizontalDistance(place)));
	}

	public Optional<Squad> weakest() {
		return enemies.stream().min(Comparator.comparingDouble(this::strength).thenComparingInt(squad -> squad.id));
	}

	private double strength(Squad squad) {
		double health = squad.members.stream().filter(BattlefieldView::fights).mapToDouble(m -> m.healthPart).sum();
		return health * squad.morale * (Groups.shoots(catalog, squad) ? ARCHERS_WITHOUT_PROTECTION : 1);
	}

	private static boolean fights(Soldier soldier) {
		return soldier.healthPart > 0;
	}

	public Vec3d middleOfTheEnemy() {
		return Armies.middle(enemies.stream().flatMap(squad -> squad.members.stream()).toList()).orElse(Vec3d.ZERO);
	}

	public double distance(Squad squad) {
		if (enemies.isEmpty()) {
			return Double.MAX_VALUE;
		}
		if (battle.isPresent() && !battle.get().near) {
			return battle.get().gap;
		}
		Vec3d own = place(squad);
		return nearest(own).map(enemy -> place(enemy).horizontalDistance(own)).orElse(Double.MAX_VALUE);
	}
}
