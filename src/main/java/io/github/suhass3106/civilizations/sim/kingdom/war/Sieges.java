package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Optional;

public final class Sieges {
	public static final int SMALLEST_RING = 10;
	public static final int SHORTEST = 4;
	public static final int LONGEST = 10;
	public static final double CAMP_DISTANCE = 72;
	public static final double RING = 100;
	public static final String STARTED = "siege_started";
	public static final String BROKEN = "siege_broken";
	public static final String SURRENDERED = "siege_surrender";

	private Sieges() {
	}

	public static boolean isClosed(CivWorldState state, int villageId) {
		return state.military.records.sieges.containsKey(villageId);
	}

	public static void daily(CivWorldState state, TopicTree topics, SimConfig config, long tick) {
		for (Village village : List.copyOf(state.villages)) {
			Optional<Kingdom> owner = Kingdoms.of(state, village.id).filter(k -> village.kind != VillageKind.OUTPOST);
			Siege siege = state.military.records.sieges.remove(village.id);
			Optional<Kingdom> besieger = owner.flatMap(k -> besieger(state, k, village));
			if (besieger.isEmpty()) {
				if (siege != null) {
					owner.ifPresent(k -> tell(k, BROKEN, village, tick));
				}
				continue;
			}
			boolean continues = siege != null && siege.besiegerId() == besieger.get().id;
			Siege next = continues ? new Siege(village.id, siege.besiegerId(), siege.days() + 1, siege.lastsDays())
				: new Siege(village.id, besieger.get().id, 0, lasts(village, config));
			if (!continues) {
				tell(besieger.get(), STARTED, village, tick);
			}
			if (next.days() < next.lastsDays()) {
				state.military.records.sieges.put(village.id, next);
			} else {
				tell(besieger.get(), SURRENDERED, village, tick);
				Occupation.capture(state, topics, besieger.get(), village, tick);
			}
		}
		state.military.records.sieges.keySet()
			.removeIf(id -> state.villages.stream().noneMatch(village -> village.id == id));
	}

	static int lasts(Village village, SimConfig config) {
		long eaten = Math.max(1, DailyStep.foodConsumption(village, config));
		return (int) Math.clamp(village.food / eaten, SHORTEST, LONGEST);
	}

	static boolean canOutlast(CivWorldState state, Army army, Village village, SimConfig config) {
		long daysWithoutFood = lasts(village, config) - SiegeSupply.suppliedDays(state, army, village, config);
		long daysWithDesertion = Math.max(0, daysWithoutFood - Supply.DESERTION_AFTER_DAYS + 1);
		return fighters(army) - army.squads.size() * daysWithDesertion >= SMALLEST_RING;
	}

	public static void takeTheHarvest(CivWorldState state, Village village, SimConfig config) {
		if (isClosed(state, village.id)) {
			village.food = Math.max(0, village.food - DailyStep.foodProduction(village, config));
		}
	}

	private static Optional<Kingdom> besieger(CivWorldState state, Kingdom owner, Village village) {
		boolean relieved = state.military.armies.stream()
			.filter(army -> !army.garrison && isAtTheRing(village, army) && fighters(army) > 0)
			.map(army -> Sides.relation(state, owner.id, army.kingdomId))
			.anyMatch(relation -> relation == Relation.SELF || relation == Relation.ALLY);
		if (relieved) {
			return Optional.empty();
		}
		long guards = Garrison.find(state, village.id).map(Sieges::fighters).orElse(0L);
		return state.kingdoms.stream()
			.filter(kingdom -> Wars.atWar(state, kingdom.id, owner.id))
			.filter(kingdom -> soldiers(state, kingdom, village) >= Math.max(SMALLEST_RING, guards))
			.findFirst();
	}

	private static long soldiers(CivWorldState state, Kingdom kingdom, Village village) {
		return state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdom.id && !army.garrison && isAtTheRing(village, army))
			.mapToLong(Sieges::fighters).sum();
	}

	static long fighters(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state == SoldierState.READY).count();
	}

	public static boolean isAtTheRing(Village village, Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList())
			.filter(middle -> TownHallClock.hallPlace(village).subtract(middle).horizontalLength()
				<= village.buildRadius + RING).isPresent();
	}

	static Vec3d camp(Village village, Vec3d from) {
		Vec3d hall = TownHallClock.hallPlace(village);
		Vec3d out = from.subtract(hall);
		double length = Math.max(1, out.horizontalLength());
		double away = village.buildRadius + CAMP_DISTANCE;
		return new Vec3d(hall.x() + out.x() / length * away, hall.y(), hall.z() + out.z() / length * away);
	}

	private static void tell(Kingdom kingdom, String event, Village village, long tick) {
		kingdom.rulers.forEach(ruler ->
			kingdom.pendingNotices.add(new NewsNotice(ruler, tick, event, List.of(village.name)).text()));
	}
}
