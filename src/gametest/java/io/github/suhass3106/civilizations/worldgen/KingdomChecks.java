package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.KingAi;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.LandChange;
import io.github.suhass3106.civilizations.sim.kingdom.LandNews;
import io.github.suhass3106.civilizations.sim.kingdom.LandReport;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.Seats;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

final class KingdomChecks {
	private static final int KINGDOMS = 5;
	private static final int DAYS = 365;
	private static final int LIBRARY_LEVEL = 3;
	private static final int REPORT_DAYS = 30;
	private static final double MIN_MEAN_APPROVAL = 35;

	private KingdomChecks() {
	}

	static void register() {
		WorldgenCheck.register("kingdomSurvivesAYear", KingdomChecks::survivesAYear);
		WorldgenCheck.register("kingdomYearInOneJump", KingdomChecks::yearInOneJump);
	}

	private static CivWorldState founded(CheckContext context) {
		CivWorldState state = new CivWorldState();
		BenchSupport.foundKingdoms(context.level(), state, KINGDOMS);
		if (state.kingdoms.size() != KINGDOMS) {
			context.fail("only " + state.kingdoms.size() + " kingdoms were founded");
		}
		state.kingdoms.forEach(kingdom -> Villages.byId(state, kingdom.capitalId).ifPresent(capital ->
			capital.buildings.add(new Building(capital.newId(), Knowledge.LIBRARY, LIBRARY_LEVEL, capital.centre, 0,
				Set.of(), 0, 0))));
		return state;
	}

	private static Simulation simulation() {
		return new Simulation(SimConfig.defaults(), RailSettings.defaults(), KingdomSettings.defaults(),
			() -> BattleRules.NONE, CivilizationsMod.TOPICS::tree);
	}

	private static void yearInOneJump(CheckContext context) {
		CivWorldState jumped = founded(context);
		CivWorldState daily = jumped.copy();
		simulation().advance(jumped, DAYS * Time.DAY);
		Simulation simulation = simulation();
		for (long day = 1; day <= DAYS; day++) {
			simulation.advance(daily, day * Time.DAY);
		}
		if (!jumped.equals(daily)) {
			context.fail("one jump of " + DAYS + " days is different from " + DAYS + " days");
		}
	}

	private static void survivesAYear(CheckContext context) {
		CivWorldState state = founded(context);
		SimConfig config = SimConfig.defaults();
		Simulation simulation = simulation();
		Map<String, String> firstFailures = new TreeMap<>();
		state.villages.forEach(village -> context.note(line(village, 0, config)));
		AtomicReference<LandNews> news = new AtomicReference<>(LandNews.NONE);
		simulation.setLandNews(news::get);
		Territory land = new Territory(WorldPlan.of(context.level()).orElseThrow(), state);
		long landTime = 0;
		for (int day = 1; day <= DAYS; day++) {
			simulation.advance(state, day * Time.DAY);
			long start = System.nanoTime();
			land = LandChange.of(land, Seats.of(state)).after();
			news.set(LandReport.of(state, land, day).get());
			landTime = Math.max(landTime, System.nanoTime() - start);
			for (Village village : state.villages) {
				noteFirst(firstFailures, village, day);
				if (day % REPORT_DAYS == 0 || day == DAYS) {
					context.note(line(village, day, config));
				}
			}
		}
		context.note("the longest report of the land took " + landTime / 1_000_000 + " ms, "
			+ state.flags.size() + " flags, relations: " + relations(state) + ", borders: " + news.get().borders());
		firstFailures.forEach((what, when) -> context.note("first " + what + ": " + when));
		state.kingdoms.forEach(kingdom -> context.note("topics of kingdom " + kingdom.id + " (" + kingdom.personality
			+ ", knowledge " + (int) Knowledge.of(state, kingdom) + "): " + Research.finished(state, kingdom.id)));
		judge(context, state);
	}

	private static Map<RelationState, Long> relations(CivWorldState state) {
		return state.kingdoms.stream()
			.flatMap(first -> state.kingdoms.stream()
				.filter(second -> second.id > first.id)
				.map(second -> Relations.state(first, second)))
			.collect(Collectors.groupingBy(Function.identity(), TreeMap::new, Collectors.counting()));
	}

	private static void noteFirst(Map<String, String> firstFailures, Village village, int day) {
		if (village.citizens.isEmpty()) {
			firstFailures.putIfAbsent("empty day of " + village.name, "day " + day);
		}
		if (village.food == 0) {
			firstFailures.putIfAbsent("day without food of " + village.name, "day " + day);
		}
		if (village.approval.value() <= MIN_MEAN_APPROVAL) {
			firstFailures.putIfAbsent("low approval of " + village.name, "day " + day);
		}
	}

	private static String line(Village village, int day, SimConfig config) {
		long adults = village.citizens.stream().filter(Citizen::livingAdult).count();
		String jobs = Arrays.stream(Job.values())
			.map(job -> job + " " + village.citizens.stream().filter(c -> c.livingAdult() && c.job == job).count() + "/"
				+ village.jobTargets.getOrDefault(job, 0))
			.collect(Collectors.joining(", "));
		return String.format(Locale.ROOT,
			"day %d %s: %d citizens (%d adults), %d beds free, food %d (+%d -%d), treasury %d, approval %.0f, need %s, %s",
			day, village.name, village.citizens.size(), adults, DailyStep.freeBeds(village), village.food,
			DailyStep.foodProduction(village, config), DailyStep.foodConsumption(village, config),
			village.treasury.balance(), village.approval.value(), village.need, jobs);
	}

	private static void judge(CheckContext context, CivWorldState state) {
		for (Kingdom kingdom : state.kingdoms) {
			if (kingdom.villageIds.size() > KingAi.FLAG_MAX_SETTLEMENTS) {
				context.fail("kingdom " + kingdom.id + " has " + kingdom.villageIds.size() + " settlements");
			}
		}
		List<Village> villages = state.villages;
		for (Village village : villages) {
			if (village.citizens.isEmpty()) {
				context.fail("settlement " + village.name + " is empty");
			}
			if (village.treasury.balance() < 0) {
				context.fail("settlement " + village.name + " has a negative treasury");
			}
		}
		double meanApproval = villages.stream().mapToDouble(v -> v.approval.value()).average().orElse(0);
		context.note("mean approval after " + DAYS + " days: " + Math.round(meanApproval));
		if (meanApproval <= MIN_MEAN_APPROVAL) {
			context.fail("mean approval " + Math.round(meanApproval) + " is not above " + MIN_MEAN_APPROVAL);
		}
	}
}
