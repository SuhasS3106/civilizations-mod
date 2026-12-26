package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

public final class KnownVillages {
	public record TownReport(Village village, Report report, OptionalLong ageTicks) {
	}

	private record LastNews(Village village, long tick) {
	}

	private final Map<Integer, LastNews> lastNews = new HashMap<>();

	public void update(CivWorldState state) {
		Set<Integer> cutOff = cutOff(state);
		lastNews.keySet().stream().filter(id -> !cutOff.contains(id)).forEach(state.military.reports::remove);
		lastNews.keySet().retainAll(cutOff);
		for (int id : cutOff) {
			Villages.byId(state, id).ifPresent(village -> sync(state, village));
		}
	}

	private void sync(CivWorldState state, Village village) {
		Report saved = state.military.reports.get(village.id);
		LastNews current = lastNews.get(village.id);
		if (current == null) {
			if (saved != null) {
				lastNews.put(village.id, new LastNews(withReport(village, saved), saved.tick()));
			} else {
				Report initial = Report.of(village, state.lastTick);
				state.military.reports.put(village.id, initial);
				lastNews.put(village.id, new LastNews(village.copy(), state.lastTick));
			}
		} else if (saved != null && saved.tick() > current.tick()) {
			lastNews.put(village.id, new LastNews(withReport(current.village(), saved), saved.tick()));
		}
	}

	private static Village withReport(Village base, Report report) {
		Village copy = base.copy();
		copy.food = report.food();
		copy.stockpile = Stockpile.restore(copy.stockpile.capacity(), report.goods());
		return copy;
	}

	private static Set<Integer> cutOff(CivWorldState state) {
		Set<Integer> cutOff = new HashSet<>();
		for (Kingdom kingdom : state.kingdoms) {
			if (!kingdom.playerRuled()) {
				continue;
			}
			kingdom.villageIds.stream().filter(id -> Sieges.isClosed(state, id)).forEach(cutOff::add);
			state.military.battles.stream()
				.flatMap(battle -> Messages.villageAt(state, kingdom, battle.place).stream())
				.forEach(village -> cutOff.add(village.id));
		}
		return cutOff;
	}

	public TownReport inspect(CivWorldState state, Village village, Optional<Vec3d> player) {
		update(state);
		OptionalLong age = ticksWithoutNews(village, player, state.lastTick);
		Village shown = known(village, player);
		Report report = age.isPresent()
			? Optional.ofNullable(state.military.reports.get(village.id)).orElseGet(() -> Report.of(shown, state.lastTick))
			: Report.of(shown, state.lastTick);
		return new TownReport(shown, report, age);
	}

	public Village known(Village village, Optional<Vec3d> player) {
		return hidden(village, player).map(LastNews::village).orElse(village);
	}

	public OptionalLong ticksWithoutNews(Village village, Optional<Vec3d> player, long now) {
		return hidden(village, player).map(news -> OptionalLong.of(Math.max(0, now - news.tick())))
			.orElseGet(OptionalLong::empty);
	}

	private Optional<LastNews> hidden(Village village, Optional<Vec3d> player) {
		boolean isThere = player.filter(place -> Messages.isAt(village, place)).isPresent();
		return isThere ? Optional.empty() : Optional.ofNullable(lastNews.get(village.id));
	}
}
