package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.UnitUpgrade;
import io.github.suhass3106.civilizations.sim.military.siege.Minefield;
import io.github.suhass3106.civilizations.sim.military.siege.SiegeDamage;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class WarRecords {
	public final Map<Integer, HallClock> clocks = new TreeMap<>();
	public final List<Truce> truces = new ArrayList<>();
	public final List<Tribute> tributes = new ArrayList<>();
	public final List<PeaceOffer> offers = new ArrayList<>();
	public final Map<Integer, Holding> holdings = new TreeMap<>();

	public final List<Demand> demands = new ArrayList<>();
	public final List<Removal> removals = new ArrayList<>();
	public final List<Raid> raids = new ArrayList<>();
	public final List<RaidCount> raidCounts = new ArrayList<>();

	public final List<Prisoner> prisoners = new ArrayList<>();
	public final List<WeaponLimit> weaponLimits = new ArrayList<>();
	public final List<Mood> moods = new ArrayList<>();

	public final Map<Integer, Siege> sieges = new TreeMap<>();
	public final Map<Integer, Long> captureDays = new TreeMap<>();
	public final List<CraftOrder> craftOrders = new ArrayList<>();
	public SiegeDamage siegeDamage = new SiegeDamage();
	public final List<UnitUpgrade> upgrades = new ArrayList<>();
	public final List<Minefield> minefields = new ArrayList<>();
	public final List<Wreck> wrecks = new ArrayList<>();
	public final List<Stalemate> stalemates = new ArrayList<>();
	public final List<Vote> votes = new ArrayList<>();
	public final List<SavedReport> savedReports = new ArrayList<>();

	public static final int MAX_SAVED_REPORTS = 20;

	public record SavedReport(int id, int kingdomId, long tick, String reason, int winnerSide, int lossesA, int lossesB,
			String enemy) {
		public static final int NOBODY = -1;
		public static final int OWN = 0;
		public static final int ENEMY = 1;
	}

	public void addReport(SavedReport report) {
		savedReports.add(report);
		long count = savedReports.stream().filter(r -> r.kingdomId() == report.kingdomId()).count();
		while (count > MAX_SAVED_REPORTS) {
			for (int i = 0; i < savedReports.size(); i++) {
				if (savedReports.get(i).kingdomId() == report.kingdomId()) {
					savedReports.remove(i);
					count--;
					break;
				}
			}
		}
	}

	public record Wreck(int id, String typeId, Vec3d position, double yaw, long metal, long expiresTick) {
	}

	public record Stalemate(int firstArmyId, int secondArmyId, long untilTick) {
		public boolean matches(int a, int b) {
			return firstArmyId == a && secondArmyId == b || firstArmyId == b && secondArmyId == a;
		}
	}

	public record CraftOrder(int id, int villageId, int buildingId, String unitId, int labourLeft) {
		public CraftOrder after(int labour) {
			return new CraftOrder(id, villageId, buildingId, unitId, labourLeft - labour);
		}
	}

	public record Siege(int villageId, int besiegerId, int days, int lastsDays) {
	}

	public record Prisoner(int villageId, int citizenId, int warId, int holderId) {
	}

	public record WeaponLimit(int kingdomId, long endDay) {
	}

	public record Mood(int kingdomId, String event, double amount) {
	}

	public record Demand(int from, int to, String good, long amount, long lastDay) {
	}

	public record Removal(int from, int to, int villageId, long lastDay) {
	}

	public record Raid(int armyId, int from, int to, int villageId, String good, long loot, boolean goesHome) {
	}

	public record RaidCount(int from, int to, int count) {
	}

	public record Holding(int villageId, int formerId, int holderId, int restlessDays) {
	}

	public record HallClock(int villageId, int holderId, long ticks) {
	}

	public record Truce(int first, int second, long endDay) {
		public boolean between(int a, int b) {
			return first == a && second == b || first == b && second == a;
		}
	}

	public record Tribute(int giver, int receiver, String good, long amount, long lastDay, long missedDay) {
		public static final long PAID = -1;

		public Tribute(int giver, int receiver, String good, long amount, long lastDay) {
			this(giver, receiver, good, amount, lastDay, PAID);
		}

		public boolean isMissed() {
			return missedDay != PAID;
		}

		Tribute missedOn(long day) {
			return new Tribute(giver, receiver, good, amount, lastDay, day);
		}
	}

	public WarRecords copy() {
		WarRecords r = new WarRecords();
		r.clocks.putAll(clocks);
		r.truces.addAll(truces);
		r.tributes.addAll(tributes);
		r.offers.addAll(offers);
		r.holdings.putAll(holdings);
		r.demands.addAll(demands);
		r.removals.addAll(removals);
		r.raids.addAll(raids);
		r.raidCounts.addAll(raidCounts);
		r.prisoners.addAll(prisoners);
		r.weaponLimits.addAll(weaponLimits);
		r.moods.addAll(moods);
		r.sieges.putAll(sieges);
		r.captureDays.putAll(captureDays);
		r.craftOrders.addAll(craftOrders);
		r.siegeDamage = siegeDamage.copy();
		r.upgrades.addAll(upgrades);
		r.minefields.addAll(minefields);
		r.wrecks.addAll(wrecks);
		r.stalemates.addAll(stalemates);
		r.votes.addAll(votes);
		r.savedReports.addAll(savedReports);
		return r;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof WarRecords r
			&& clocks.equals(r.clocks)
			&& truces.equals(r.truces)
			&& tributes.equals(r.tributes)
			&& offers.equals(r.offers)
			&& holdings.equals(r.holdings)
			&& demands.equals(r.demands)
			&& removals.equals(r.removals)
			&& raids.equals(r.raids)
			&& raidCounts.equals(r.raidCounts)
			&& prisoners.equals(r.prisoners)
			&& weaponLimits.equals(r.weaponLimits)
			&& moods.equals(r.moods)
			&& sieges.equals(r.sieges)
			&& captureDays.equals(r.captureDays)
			&& craftOrders.equals(r.craftOrders)
			&& siegeDamage.equals(r.siegeDamage)
			&& upgrades.equals(r.upgrades)
			&& minefields.equals(r.minefields)
			&& wrecks.equals(r.wrecks)
			&& stalemates.equals(r.stalemates)
			&& votes.equals(r.votes)
			&& savedReports.equals(r.savedReports);
	}

	@Override
	public int hashCode() {
		return Objects.hash(clocks, truces, tributes, offers, holdings, demands, removals, raids, raidCounts,
			prisoners, weaponLimits, moods, sieges, captureDays, craftOrders, siegeDamage, upgrades,
			minefields, wrecks, stalemates, votes, savedReports);
	}
}
