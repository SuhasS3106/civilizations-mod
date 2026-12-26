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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Encounters {
	public static final double MEET = 40;
	public static final double ALARM = 96;
	private static final String SEEN_AT_NIGHT = "seen_at_night";
	private static final long NIGHT_STARTS = 13_000;
	private static final long NIGHT_ENDS = 23_000;
	private static final int ROW = 6;
	private static final double SPACE = 1.5;
	private static final int CELL = 128;

	private record Entry(Army army, Vec3d middle, double seen, boolean fights) {
	}

	private Encounters() {
	}

	public static void step(CivWorldState state, BattleRules rules, Garrison.Units guards, long step) {
		if (state.military.wars.isEmpty() && state.military.records.raids.isEmpty()
				|| state.military.armies.stream().allMatch(army -> army.garrison)) {
			return;
		}
		boolean night = isNight(step);
		Map<Long, List<Entry>> fieldGrid = new HashMap<>();
		double maxSeen = 1.0;
		for (Army army : state.military.armies) {
			if (army.garrison) {
				continue;
			}
			Optional<Vec3d> mid = middle(army);
			if (mid.isEmpty()) {
				continue;
			}
			double seenVal = seen(rules, army, night);
			if (seenVal > maxSeen) {
				maxSeen = seenVal;
			}
			Entry entry = new Entry(army, mid.get(), seenVal, canFight(army));
			fieldGrid.computeIfAbsent(cellKey(mid.get()), ignored -> new ArrayList<>()).add(entry);
		}
		int alarmSpan = Math.max(1, (int) Math.ceil(ALARM * maxSeen / CELL));
		for (Village village : List.copyOf(state.villages)) {
			if (enemyIsNear(state, village, fieldGrid, alarmSpan)) {
				Garrison.of(state, village, guards).ifPresent(army -> gather(army, village));
			}
		}
		Map<Long, List<Entry>> fightGrid = new HashMap<>();
		Map<Integer, Entry> byId = new HashMap<>();
		double maxFightSeen = 1.0;
		for (Army army : state.military.armies) {
			if (!canFight(army)) {
				continue;
			}
			Optional<Vec3d> mid = middle(army);
			if (mid.isEmpty()) {
				continue;
			}
			double seenVal = seen(rules, army, night);
			if (seenVal > maxFightSeen) {
				maxFightSeen = seenVal;
			}
			Entry entry = new Entry(army, mid.get(), seenVal, true);
			byId.put(army.id, entry);
			fightGrid.computeIfAbsent(cellKey(mid.get()), ignored -> new ArrayList<>()).add(entry);
		}
		int meetSpan = Math.max(1, (int) Math.ceil(MEET * maxFightSeen / CELL));
		for (Army army : List.copyOf(state.military.armies)) {
			Entry self = byId.get(army.id);
			if (self != null && Battles.battleOf(state, army.id).isEmpty()) {
				nearestEnemy(state, self, fightGrid, meetSpan, step * FarBattle.STEP_TICKS)
					.ifPresent(enemy -> meet(state, rules, army, enemy, step));
			}
		}
	}

	private static long cellKey(Vec3d place) {
		return pack(Math.floorDiv((int) Math.floor(place.x()), CELL), Math.floorDiv((int) Math.floor(place.z()), CELL));
	}

	private static long pack(int cx, int cz) {
		return (((long) cx) << 32) | (cz & 0xffffffffL);
	}

	private static boolean isNight(long step) {
		long time = Math.floorMod(step * FarBattle.STEP_TICKS, Fatigue.DAY);
		return time >= NIGHT_STARTS && time < NIGHT_ENDS;
	}

	private static double seen(BattleRules rules, Army army, boolean night) {
		return night ? army.squads.stream().mapToDouble(squad -> rules.catalog().unit(squad.unitId)
			.map(type -> type.ai().parameters().getOrDefault(SEEN_AT_NIGHT, 1.0)).orElse(1.0)).max().orElse(1) : 1;
	}

	private static boolean enemyIsNear(CivWorldState state, Village village, Map<Long, List<Entry>> grid, int span) {
		Optional<Kingdom> owner = Kingdoms.of(state, village.id);
		if (owner.isEmpty()) {
			return false;
		}
		Vec3d centre = new Vec3d(village.centre.x(), village.centre.y(), village.centre.z());
		int cx = Math.floorDiv(village.centre.x(), CELL);
		int cz = Math.floorDiv(village.centre.z(), CELL);
		int ownerId = owner.get().id;
		for (int dx = -span; dx <= span; dx++) {
			for (int dz = -span; dz <= span; dz++) {
				List<Entry> entries = grid.get(pack(cx + dx, cz + dz));
				if (entries == null) {
					continue;
				}
				for (Entry entry : entries) {
					if (Sides.relation(state, ownerId, entry.army().kingdomId) == Relation.ENEMY
							&& entry.middle().subtract(centre).horizontalLength() <= ALARM * entry.seen()) {
						return true;
					}
				}
			}
		}
		return false;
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

	private static boolean canFight(Army army) {
		return !army.isAboard() && !Marches.inTheNether(army) && army.squads.stream().filter(Line::fights)
			.flatMap(squad -> squad.members.stream()).anyMatch(Line::fights);
	}

	private static Optional<Vec3d> middle(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
	}

	private static Optional<Army> nearestEnemy(CivWorldState state, Entry self, Map<Long, List<Entry>> grid, int span, long tick) {
		Vec3d place = self.middle();
		int cx = Math.floorDiv((int) Math.floor(place.x()), CELL);
		int cz = Math.floorDiv((int) Math.floor(place.z()), CELL);
		Army best = null;
		double bestDist = Double.MAX_VALUE;
		for (int dx = -span; dx <= span; dx++) {
			for (int dz = -span; dz <= span; dz++) {
				List<Entry> entries = grid.get(pack(cx + dx, cz + dz));
				if (entries == null) {
					continue;
				}
				for (Entry other : entries) {
					if (self.army().garrison && other.army().garrison) {
						continue;
					}
					if (Sides.relation(state, self.army().kingdomId, other.army().kingdomId) != Relation.ENEMY) {
						continue;
					}
					if (inStalemateCooldown(state, self.army().id, other.army().id, tick)) {
						continue;
					}
					double dist = other.middle().subtract(place).horizontalLength();
					if (dist <= MEET * Math.min(self.seen(), other.seen())
							&& (best == null || dist < bestDist
								|| (Double.compare(dist, bestDist) == 0 && other.army().id < best.id))) {
						best = other.army();
						bestDist = dist;
					}
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static boolean inStalemateCooldown(CivWorldState state, int a, int b, long tick) {
		state.military.records.stalemates.removeIf(st -> st.untilTick() <= tick);
		return state.military.records.stalemates.stream().anyMatch(st -> st.matches(a, b) && st.untilTick() > tick);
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
