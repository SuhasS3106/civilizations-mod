package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record BattlefieldView(List<Squad> friends, List<Squad> enemies, Optional<Battle> battle, MilitaryCatalog catalog) {
	private static final double ARCHERS_WITHOUT_PROTECTION = 0.5;

	public BattlefieldView {
		friends = List.copyOf(friends);
		enemies = List.copyOf(enemies);
	}

	public static BattlefieldView of(CivWorldState state, Army army, MilitaryCatalog catalog) {
		Optional<Battle> battle = Battles.battleOf(state, army.id);
		List<Squad> enemies = battle.stream().flatMap(b -> b.sides.stream())
			.filter(side -> !side.armyIds().contains(army.id))
			.flatMap(side -> state.military.armies.stream().filter(other -> side.armyIds().contains(other.id)))
			.flatMap(other -> other.squads.stream())
			.filter(squad -> !squad.members.isEmpty() && !squad.broken())
			.toList();
		return new BattlefieldView(army.squads, enemies, battle, catalog);
	}

	public static Vec3d place(Squad squad) {
		return Battles.middle(squad.members).orElse(Vec3d.ZERO);
	}

	public Optional<Squad> nearest(Vec3d place) {
		return enemies.stream()
			.min(Comparator.comparingDouble(enemy -> place(enemy).subtract(place).horizontalLength()));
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
		return Battles.middle(enemies.stream().flatMap(squad -> squad.members.stream()).toList()).orElse(Vec3d.ZERO);
	}

	public double distance(Squad squad) {
		if (enemies.isEmpty()) {
			return Double.MAX_VALUE;
		}
		if (battle.isPresent() && !battle.get().near) {
			return battle.get().gap;
		}
		Vec3d own = place(squad);
		return nearest(own).map(enemy -> place(enemy).subtract(own).horizontalLength()).orElse(Double.MAX_VALUE);
	}
}
