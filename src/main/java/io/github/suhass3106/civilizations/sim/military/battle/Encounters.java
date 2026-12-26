package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Fatigue;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class Encounters {
	public static final double MEET = 40;
	public static final double ALARM = 96;
	private static final String SEEN_AT_NIGHT = "seen_at_night";
	private static final long NIGHT_STARTS = 13_000;
	private static final long NIGHT_ENDS = 23_000;
	private static final int ROW = 6;
	private static final double SPACE = 1.5;

	private Encounters() {
	}

	public static void step(CivWorldState state, BattleRules rules, Garrison.Units guards, long step) {
		if (state.military.wars.isEmpty() && state.military.records.raids.isEmpty()
				||state.military.armies.stream().allMatch(army -> army.garrison)) {
			return;
		}
		for (Village village : List.copyOf(state.villages)) {
			if (enemyIsNear(state, rules, village, step)) {
				Garrison.of(state, village, guards).ifPresent(army -> gather(army, village));
			}
		}
		for (Army army : List.copyOf(state.military.armies)) {
			if (isReady(state, army)) {
				nearestEnemy(state, rules, army, step).ifPresent(enemy -> meet(state, rules, army, enemy, step));
			}
		}
	}

	private static boolean isNight(long step) {
		long time = Math.floorMod(step * FarBattle.STEP_TICKS, Fatigue.DAY);
		return time >= NIGHT_STARTS && time < NIGHT_ENDS;
	}

	private static double seen(BattleRules rules, Army army, long step) {
		return isNight(step) ? army.squads.stream().mapToDouble(squad -> rules.catalog().unit(squad.unitId)
			.map(type -> type.ai().parameters().getOrDefault(SEEN_AT_NIGHT, 1.0)).orElse(1.0)).max().orElse(1) : 1;
	}

	private static boolean enemyIsNear(CivWorldState state, BattleRules rules, Village village, long step) {
		Optional<Kingdom> owner = Kingdoms.of(state, village.id);
		Vec3d centre = new Vec3d(village.centre.x(), village.centre.y(), village.centre.z());
		return owner.isPresent() && state.military.armies.stream()
			.filter(army -> !army.garrison
				&& Sides.relation(state, owner.get().id, army.kingdomId) == Relation.ENEMY)
			.anyMatch(army -> distance(army, centre) <= ALARM * seen(rules, army, step));
	}

	private static void gather(Army army, Village village) {
		int index = 0;
		for (var squad : army.squads) {
			for (Soldier soldier : squad.members) {
				double away = Math.hypot(soldier.position.x() - village.centre.x(),
					soldier.position.z() - village.centre.z());
				if (away > Math.max(village.buildRadius, ALARM)) {
					soldier.position = new Vec3d(village.centre.x() + index % ROW * SPACE, village.centre.y(),
						village.centre.z() + index / ROW * SPACE);
				}
				index++;
			}
		}
	}

	private static boolean isReady(CivWorldState state, Army army) {
		return canFight(army) && Battles.battleOf(state, army.id).isEmpty();
	}

	private static boolean canFight(Army army) {
		return !army.isAboard() && !Marches.inTheNether(army) && army.squads.stream().filter(Line::fights)
			.flatMap(squad -> squad.members.stream()).anyMatch(Line::fights);
	}

	private static Optional<Vec3d> middle(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
	}

	private static Optional<Army> nearestEnemy(CivWorldState state, BattleRules rules, Army army, long step) {
		Vec3d place = middle(army).orElseThrow();
		return state.military.armies.stream()
			.filter(other -> Sides.relation(state, army.kingdomId, other.kingdomId) == Relation.ENEMY && canFight(other))
			.filter(other -> !(army.garrison && other.garrison) && distance(other, place)
				<= MEET * Math.min(seen(rules, army, step), seen(rules, other, step)))
			.min(Comparator.comparingDouble((Army other) -> distance(other, place)).thenComparingInt(other -> other.id));
	}

	private static double distance(Army army, Vec3d place) {
		return middle(army).map(at -> at.subtract(place).horizontalLength()).orElse(Double.MAX_VALUE);
	}

	private static void meet(CivWorldState state, BattleRules rules, Army army, Army enemy, long step) {
		Vec3d place = middle(army).orElseThrow().add(middle(enemy).orElseThrow()).scale(0.5);
		long tick = step * FarBattle.STEP_TICKS;
		attack(army, place, tick);
		Optional<Battle> running = Battles.battleOf(state, enemy.id);
		if (running.isPresent()) {
			Battles.join(state, running.get(), army);
			return;
		}
		attack(enemy, place, tick);
		Battles.start(state, rules, army, enemy, place, step);
	}

	private static void attack(Army army, Vec3d place, long tick) {
		army.squads.stream().filter(squad -> !squad.order.type().equals(Order.RETREAT))
			.forEach(squad -> squad.order =
				Order.of(Order.ATTACK, new OrderTarget.Place(place), squad.order.giver(), tick));
	}
}
