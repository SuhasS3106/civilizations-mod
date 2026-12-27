package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Demand;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Raid;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.RaidCount;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Truce;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class Raids {
	public static final int DAYS_TO_ANSWER = 2;
	public static final int QUIET_DAYS = 10;
	public static final int RAIDS_BEFORE_A_WAR = 2;
	public static final long DEMANDED = 64;
	public static final double LOOT_PART = 0.2;
	public static final double PAY_CHANCE = 0.8;
	public static final int ANGER = -10;
	public static final String RAID = "raid";
	private static final String DEMANDS = "demands_goods";
	private static final String RAIDED = "raided";

	private Raids() {
	}

	public static boolean between(CivWorldState state, int a, int b) {
		return state.military.records.raids.stream()
			.anyMatch(raid -> raid.from() == a && raid.to() == b || raid.from() == b && raid.to() == a);
	}

	static boolean isBusy(CivWorldState state, int kingdomId) {
		return state.military.records.demands.stream().anyMatch(demand -> demand.from() == kingdomId)
			|| state.military.records.raids.stream().anyMatch(raid -> raid.from() == kingdomId);
	}

	static boolean isRaiding(CivWorldState state, int armyId) {
		return state.military.records.raids.stream().anyMatch(raid -> raid.armyId() == armyId);
	}

	static void demand(CivWorldState state, Kingdom king, Kingdom enemy, String good, double chance, long day) {
		Demand demand = new Demand(king.id, enemy.id, good, DEMANDED, day + DAYS_TO_ANSWER);
		state.military.records.demands.add(demand);
		if (enemy.playerRuled()) {
			tell(state, enemy, DEMANDS, List.of(king.name, Long.toString(DEMANDED), shortName(good)));
		} else if (chance >= PAY_CHANCE) {
			pay(state, demand, day);
		}
	}

	public static boolean pay(CivWorldState state, Demand demand, long day) {
		Optional<Village> from = capital(state, demand.to());
		Optional<Village> to = capital(state, demand.from());
		if (from.isEmpty() || to.isEmpty() || from.get().stockpile.count(demand.good()) < demand.amount()) {
			return false;
		}
		long overflow = to.get().stockpile.add(demand.good(), demand.amount());
		from.get().stockpile.remove(demand.good(), demand.amount() - overflow);
		state.military.records.demands.remove(demand);
		state.military.records.truces.add(new Truce(demand.from(), demand.to(), day + QUIET_DAYS));
		return true;
	}

	public static void refuse(CivWorldState state, Demand demand, long day) {
		int index = state.military.records.demands.indexOf(demand);
		if (index >= 0) {
			state.military.records.demands.set(index,
				new Demand(demand.from(), demand.to(), demand.good(), demand.amount(), day - 1));
		}
	}

	static Optional<Demand> unpaid(CivWorldState state, int kingdomId, long day) {
		return state.military.records.demands.stream()
			.filter(demand -> demand.from() == kingdomId && day >= demand.lastDay()).findFirst();
	}

	static boolean isPatient(CivWorldState state, Demand demand) {
		return count(state, demand.from(), demand.to()) < RAIDS_BEFORE_A_WAR;
	}

	static void start(CivWorldState state, RoutePlanner routes, Demand demand, Army army, Village target) {
		WarRecords records = state.military.records;
		records.demands.remove(demand);
		int before = count(state, demand.from(), demand.to());
		records.raidCounts.removeIf(count -> count.from() == demand.from() && count.to() == demand.to());
		records.raidCounts.add(new RaidCount(demand.from(), demand.to(), before + 1));
		Raid raid = new Raid(army.id, demand.from(), demand.to(), target.id, demand.good(), 0, false);
		records.raids.add(raid);
		march(state, routes, raid);
	}

	private static int count(CivWorldState state, int from, int to) {
		return state.military.records.raidCounts.stream()
			.filter(count -> count.from() == from && count.to() == to).mapToInt(RaidCount::count).sum();
	}

	static void forget(CivWorldState state, int a, int b) {
		state.military.records.raidCounts.removeIf(count ->
			count.from() == a && count.to() == b || count.from() == b && count.to() == a);
		state.military.records.demands.removeIf(demand ->
			demand.from() == a && demand.to() == b || demand.from() == b && demand.to() == a);
	}

	public static void daily(CivWorldState state, RoutePlanner routes) {
		WarRecords records = state.military.records;
		records.demands.removeIf(demand -> gone(state, demand.from()) || gone(state, demand.to()));
		records.raidCounts.removeIf(count -> gone(state, count.from()) || gone(state, count.to()));
		records.raids.forEach(raid -> march(state, routes, raid));
	}

	public static void step(CivWorldState state, RoutePlanner routes) {
		for (Raid raid : List.copyOf(state.military.records.raids)) {
			Optional<Army> army = Armies.byId(state, raid.armyId()).filter(a -> middle(a).isPresent());
			if (army.isEmpty() || army.get().kingdomId != raid.from() || destination(state, raid).isEmpty()) {
				state.military.records.raids.remove(raid);
			} else if (Battles.battleOf(state, raid.armyId()).isEmpty()) {
				step(state, routes, raid, army.get());
			}
		}
	}

	private static void step(CivWorldState state, RoutePlanner routes, Raid raid, Army army) {
		boolean isThere = destination(state, raid)
			.filter(town -> TownHallClock.isAtTheHall(town, middle(army).orElseThrow())).isPresent();
		if (army.squads.stream().allMatch(Squad::broken)) {
			if (!raid.goesHome() || raid.loot() > 0) {
				capital(state, raid.to()).ifPresent(town -> town.stockpile.add(raid.good(), raid.loot()));
				goHome(state, routes, raid, 0);
			} else if (isThere) {
				state.military.records.raids.remove(raid);
			}
		} else if (isThere && raid.goesHome()) {
			destination(state, raid).orElseThrow().stockpile.add(raid.good(), raid.loot());
			state.military.records.raids.remove(raid);
		} else if (isThere) {
			goHome(state, routes, raid, loot(state, raid));
		}
	}

	private static long loot(CivWorldState state, Raid raid) {
		Village town = destination(state, raid).orElseThrow();
		long space = capital(state, raid.from())
			.map(home -> Math.max(0, home.stockpile.capacity() - home.stockpile.total())).orElse(0L);
		long loot = Math.min(space, (long) (town.stockpile.count(raid.good()) * LOOT_PART));
		town.stockpile.remove(raid.good(), loot);
		Kingdoms.byId(state, raid.to()).ifPresent(victim -> {
			Relations.event(victim, raid.from(), RAID, ANGER);
			tell(state, victim, RAIDED, List.of(Kingdoms.byId(state, raid.from()).map(k -> k.name).orElse(""),
				town.name, Long.toString(loot), shortName(raid.good())));
		});
		return loot;
	}

	private static void goHome(CivWorldState state, RoutePlanner routes, Raid raid, long loot) {
		Raid home = new Raid(raid.armyId(), raid.from(), raid.to(), raid.villageId(), raid.good(), loot, true);
		state.military.records.raids.set(state.military.records.raids.indexOf(raid), home);
		Armies.byId(state, raid.armyId()).ifPresent(Marches::stop);
		march(state, routes, home);
	}

	private static void march(CivWorldState state, RoutePlanner routes, Raid raid) {
		Optional<Army> army = Armies.byId(state, raid.armyId());
		Optional<Vec3d> from = army.filter(a -> a.march == null).flatMap(Raids::middle);
		Optional<Village> to = destination(state, raid);
		if (from.isPresent() && to.isPresent()) {
			routes.plan(state, army.get(), from.get(), TownHallClock.hallPlace(to.get()), march -> {
				if (state.military.records.raids.contains(raid) && Battles.battleOf(state, raid.armyId()).isEmpty()
						&& Armies.byId(state, raid.armyId()).filter(a -> a.march == null).isPresent()) {
					Marches.start(state, raid.armyId(), march, Order.Giver.king(raid.from()));
				}
			});
		}
	}

	private static Optional<Village> destination(CivWorldState state, Raid raid) {
		return raid.goesHome() ? capital(state, raid.from()) : Villages.byId(state, raid.villageId())
			.filter(town -> Kingdoms.of(state, town.id).filter(k -> k.id == raid.to()).isPresent());
	}

	private static Optional<Village> capital(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).flatMap(kingdom -> Villages.byId(state, kingdom.capitalId));
	}

	private static Optional<Vec3d> middle(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
	}

	private static boolean gone(CivWorldState state, int kingdomId) {
		return Kingdoms.byId(state, kingdomId).isEmpty();
	}

	private static String shortName(String good) {
		return good.substring(good.indexOf(':') + 1);
	}

	private static void tell(CivWorldState state, Kingdom kingdom, String event, List<String> words) {
		kingdom.rulers.forEach(ruler ->
			kingdom.pendingNotices.add(new NewsNotice(ruler, state.lastTick, event, words).text()));
	}
}
