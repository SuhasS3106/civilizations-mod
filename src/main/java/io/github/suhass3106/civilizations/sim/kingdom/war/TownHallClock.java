package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.HallClock;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public final class TownHallClock {
	public static final long HOLD_TICKS = Time.DAY;
	public static final double RADIUS = 24;
	public static final long OFFLINE_GRACE_TICKS = 6_000;
	public static final double BATTLE_GRACE_RADIUS = 128;
	private static final String LONE_PLAYERS_CAPTURE = "on";
	private static final int CELL = 64;

	private record Fighter(int kingdomId, Vec3d position) {
	}

	private TownHallClock() {
	}

	public static void advance(CivWorldState state, TopicTree topics, PlayerPlaces players, long tick, long ticks,
			boolean live) {
		if (state.military.wars.isEmpty()) {
			state.military.records.clocks.clear();
			return;
		}
		Map<Long, List<Fighter>> fighters = indexFighters(state);
		for (Village village : List.copyOf(state.villages)) {
			Optional<Kingdom> owner = Kingdoms.of(state, village.id);
			if (village.kind == VillageKind.OUTPOST || owner.isEmpty()
					|| state.military.wars.stream().noneMatch(w -> isIn(w.attackers, w.defenders, owner.get().id))) {
				state.military.records.clocks.remove(village.id);
				continue;
			}
			advance(state, topics, players, village, owner.get(), fighters, tick, ticks, live);
		}
	}

	private static Map<Long, List<Fighter>> indexFighters(CivWorldState state) {
		Map<Long, List<Fighter>> grid = new HashMap<>();
		for (var army : state.military.armies) {
			for (Squad squad : army.squads) {
				if (squad.inactive || squad.broken()) {
					continue;
				}
				for (Soldier soldier : squad.members) {
					if (soldier.state == SoldierState.READY || soldier.state == SoldierState.WOUNDED) {
						long key = cellKey(soldier.position);
						grid.computeIfAbsent(key, ignored -> new ArrayList<>())
							.add(new Fighter(army.kingdomId, soldier.position));
					}
				}
			}
		}
		return grid;
	}

	private static long cellKey(Vec3d place) {
		return pack(Math.floorDiv((int) Math.floor(place.x()), CELL), Math.floorDiv((int) Math.floor(place.z()), CELL));
	}

	private static long pack(int cx, int cz) {
		return (((long) cx) << 32) | (cz & 0xffffffffL);
	}

	private static boolean isIn(Set<Integer> attackers, Set<Integer> defenders, int kingdomId) {
		return attackers.contains(kingdomId) || defenders.contains(kingdomId);
	}

	private static void advance(CivWorldState state, TopicTree topics, PlayerPlaces players, Village village,
			Kingdom owner, Map<Long, List<Fighter>> fighters, long tick, long ticks, boolean live) {
		Map<Integer, Integer> enemies = new TreeMap<>();
		boolean defended = countSoldiers(state, village, owner, fighters, enemies);
		defended |= countPlayers(state, players, village, owner, enemies);
		HallClock clock = state.military.records.clocks.get(village.id);
		Optional<Integer> holder = holder(clock, enemies);
		if (holder.isEmpty()) {
			state.military.records.clocks.remove(village.id);
			return;
		}
		long before = clock != null && clock.holderId() == holder.get() ? clock.ticks() : 0;
		boolean runs = !defended && canCount(state, players, owner, village, holder.get(), tick, live);
		HallClock now = new HallClock(village.id, holder.get(), before + (runs ? ticks : 0));
		state.military.records.clocks.put(village.id, now);
		if (runs && now.ticks() >= needed(village)) {
			state.military.records.clocks.remove(village.id);
			Kingdoms.byId(state, holder.get())
				.ifPresent(winner -> Occupation.capture(state, topics, winner, village, tick));
		}
	}

	private static Optional<Integer> holder(HallClock clock, Map<Integer, Integer> enemies) {
		return clock != null && enemies.containsKey(clock.holderId())
			? Optional.of(clock.holderId())
			: enemies.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
	}

	public static boolean hasOnlineMember(CivWorldState state, PlayerPlaces players, Kingdom kingdom) {
		return Members.of(state, kingdom.id).stream().anyMatch(m -> players.isOnline(m.player()));
	}

	private static boolean battleNear(CivWorldState state, Village village) {
		Vec3d hall = hallPlace(village);
		return state.military.battles.stream()
			.anyMatch(b -> b.place.horizontalDistance(hall) <= BATTLE_GRACE_RADIUS);
	}

	private static boolean canCount(CivWorldState state, PlayerPlaces players, Kingdom owner, Village village,
			int holderId, long tick, boolean live) {
		boolean npcHolder = Kingdoms.byId(state, holderId).filter(Kingdom::playerRuled).isEmpty();
		if (!owner.playerRuled()) {
			return live || npcHolder;
		}
		if (!live) {
			return false;
		}
		boolean online = hasOnlineMember(state, players, owner);
		if (online) {
			if (battleNear(state, village)) {
				owner.offlineGraceUntil = tick + OFFLINE_GRACE_TICKS;
			}
			return true;
		}
		if (owner.villageIds.size() <= 1) {
			return false;
		}
		return tick < owner.offlineGraceUntil;
	}

	public static long needed(Village village) {
		return hall(village).isPresent() ? HOLD_TICKS : 0;
	}

	private static Optional<Building> hall(Village village) {
		return village.buildings.stream().filter(b -> b.definitionId().equals(Building.TOWN_HALL)).findFirst();
	}

	public static Vec3d hallPlace(Village village) {
		Pos hall = hall(village).map(Building::origin).orElse(village.centre);
		return new Vec3d(hall.x(), hall.y(), hall.z());
	}

	static boolean isAtTheHall(Village village, Vec3d place) {
		return hallPlace(village).horizontalDistance(place) <= RADIUS;
	}

	private static boolean countSoldiers(CivWorldState state, Village village, Kingdom owner,
			Map<Long, List<Fighter>> fighters, Map<Integer, Integer> enemies) {
		Vec3d hall = hallPlace(village);
		int cx = Math.floorDiv((int) Math.floor(hall.x()), CELL);
		int cz = Math.floorDiv((int) Math.floor(hall.z()), CELL);
		Map<Integer, Integer> counts = new HashMap<>();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				List<Fighter> bucket = fighters.get(pack(cx + dx, cz + dz));
				if (bucket == null) {
					continue;
				}
				for (Fighter fighter : bucket) {
					if (hall.horizontalDistance(fighter.position()) <= RADIUS) {
						counts.merge(fighter.kingdomId(), 1, Integer::sum);
					}
				}
			}
		}
		boolean defended = false;
		for (Map.Entry<Integer, Integer> entry : counts.entrySet()) {
			defended |= add(state, owner, entry.getKey(), entry.getValue(), enemies);
		}
		return defended;
	}

	private static boolean countPlayers(CivWorldState state, PlayerPlaces players, Village village, Kingdom owner,
			Map<Integer, Integer> enemies) {
		boolean alone = PlaytestSwitch.LONE_CAPTURE.value(state).equals(LONE_PLAYERS_CAPTURE);
		Map<Integer, Integer> attackers = alone ? enemies : new TreeMap<>();
		boolean defended = false;
		for (Kingdom kingdom : state.kingdoms) {
			int present = (int) Members.players(state, kingdom).stream().flatMap(player -> players.of(player).stream())
				.filter(place -> isAtTheHall(village, place)).count();
			defended |= present > 0 && add(state, owner, kingdom.id, present, attackers);
		}
		return defended;
	}

	private static boolean add(CivWorldState state, Kingdom owner, int kingdomId, int present,
			Map<Integer, Integer> enemies) {
		Relation relation = Sides.relation(state, owner.id, kingdomId);
		if (Wars.atWar(state, owner.id, kingdomId)) {
			enemies.merge(kingdomId, present, Integer::sum);
		}
		return relation == Relation.SELF || relation == Relation.ALLY;
	}
}
