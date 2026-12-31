package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Citizens;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.PublicServices;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

public final class StationTowns {
	public static final int HAMLET_DISTANCE = 400;
	public static final int TOWN_CITIZENS = 15;
	public static final int HOUSE_POINTS = 8;
	public static final int MAX_POINTS_PER_DAY = 4;
	public static final int IDLE_DAYS_BEFORE_LEAVING = 14;
	public static final long TOWN_COINS = 100;
	public static final int WEEK_DAYS = 7;
	public static final int MOVE_IN_PER_DAY = 2;

	public enum Stage {
		OUTPOST,
		HAMLET,
		TOWN
	}

	private StationTowns() {
	}

	public static int growthPoints(int freeJobs, int goodsMoved) {
		return Math.min(MAX_POINTS_PER_DAY, 1 + freeJobs / 4 + goodsMoved / 200);
	}

	public static void daily(CivWorldState state, Village outpost, long day) {
		if (outpost.kind != VillageKind.OUTPOST) {
			return;
		}
		if (outpost.stage == Stage.OUTPOST && qualifies(state, outpost)) {
			outpost.stage = Stage.HAMLET;
			outpost.log("station town started");
		}
		if (outpost.stage == Stage.HAMLET) {
			growHamlet(state, outpost);
		}
		if (day % WEEK_DAYS == 0) {
			outpost.goodsMovedThisWeek = 0;
		}
	}

	private static boolean qualifies(CivWorldState state, Village outpost) {
		return hasStation(outpost)
			&& outpost.goodsMovedThisWeek > 0
			&& freeJobs(outpost) > 0
			&& farFromSettlements(state, outpost);
	}

	private static void growHamlet(CivWorldState state, Village outpost) {
		int free = freeJobs(outpost);
		boolean stalled = outpost.goodsMovedThisWeek == 0 && free == 0;
		outpost.idleDays = stalled ? outpost.idleDays + 1 : 0;
		if (!stalled || outpost.idleDays < IDLE_DAYS_BEFORE_LEAVING) {
			outpost.growthPoints += growthPoints(free, outpost.goodsMovedThisWeek);
		}
		if (outpost.growthPoints >= HOUSE_POINTS) {
			outpost.growthPoints -= HOUSE_POINTS;
			outpost.log("a house is due at the station");
		}
		moveInFromParent(state, outpost);
		if (outpost.idleDays >= IDLE_DAYS_BEFORE_LEAVING && (outpost.idleDays - IDLE_DAYS_BEFORE_LEAVING) % 2 == 0) {
			leaveToParent(state, outpost);
		}
		if (living(outpost) >= TOWN_CITIZENS) {
			becomeTown(state, outpost);
		}
	}

	private static void moveInFromParent(CivWorldState state, Village outpost) {
		Optional<Village> parent = Claims.payer(state, outpost);
		if (parent.isEmpty() || parent.get() == outpost) {
			return;
		}
		long beds = Math.max(0, freeBeds(outpost));
		parent.get().citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.IDLE)
			.sorted(Comparator.comparingInt(c -> c.id))
			.limit(Math.min(MOVE_IN_PER_DAY, beds))
			.toList()
			.forEach(c -> Citizens.move(c, parent.get(), outpost));
	}

	private static void leaveToParent(CivWorldState state, Village outpost) {
		Optional<Village> parent = Claims.payer(state, outpost);
		if (parent.isEmpty() || living(outpost) <= 1) {
			return;
		}
		outpost.citizens.stream()
			.filter(Citizen::livingAdult)
			.min(Comparator.comparingInt(c -> c.id))
			.ifPresent(c -> Citizens.move(c, outpost, parent.get()));
	}

	private static void becomeTown(CivWorldState state, Village outpost) {
		Optional<Village> parent = Claims.payer(state, outpost);
		parent.ifPresent(p -> outpost.treasury.deposit(p.treasury.withdrawUpTo(TOWN_COINS)));
		outpost.kind = VillageKind.SETTLEMENT;
		outpost.stage = Stage.TOWN;
		outpost.parentId = null;
		outpost.name = outpost.resource == null ? outpost.name : TownNames.of(outpost.resource);
		outpost.idleDays = 0;
		outpost.log("became a town");
	}

	static boolean hasStation(Village outpost) {
		return outpost.buildings.stream().anyMatch(b -> b.definitionId().equals(PublicServices.TRAIN_STATION));
	}

	static int freeJobs(Village outpost) {
		return outpost.buildings.stream()
			.mapToInt(b -> Math.max(0, slots(outpost, b) - assigned(outpost, b)))
			.sum();
	}

	private static int slots(Village outpost, Building building) {
		Effects effects = outpost.buildingEffects.get(building.id());
		return effects == null ? 0 : effects.jobSlots();
	}

	private static int assigned(Village outpost, Building building) {
		return (int) outpost.citizens.stream()
			.filter(c -> !c.dead)
			.filter(c -> Objects.equals(c.workplaceOverride != null ? c.workplaceOverride : c.workplaceId, building.id()))
			.count();
	}

	private static boolean farFromSettlements(CivWorldState state, Village outpost) {
		return state.villages.stream()
			.filter(v -> v.kind == VillageKind.SETTLEMENT)
			.allMatch(v -> v.centre.horizontalDistance(outpost.centre) >= HAMLET_DISTANCE);
	}

	private static long freeBeds(Village outpost) {
		long beds = outpost.buildings.stream().mapToLong(Building::beds).sum();
		return beds - living(outpost);
	}

	private static long living(Village village) {
		return village.citizens.stream().filter(c -> !c.dead).count();
	}
}
