package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

public final class KnownVillages {
	public record TownReport(Village village, Report report, OptionalLong ageTicks) {
	}

	private record LastNews(Village village, long tick) {
	}

	private final Map<Integer, LastNews> lastNews = new HashMap<>();

	public void update(CivWorldState state) {
		lastNews.keySet().retainAll(state.military.reports.keySet());
		state.military.reports.forEach((id, report) ->
			Villages.byId(state, id).ifPresent(village -> sync(village, report)));
	}

	private void sync(Village village, Report report) {
		LastNews current = lastNews.get(village.id);
		if (current == null) {
			lastNews.put(village.id, new LastNews(withReport(village, report), report.tick()));
		} else if (report.tick() > current.tick()) {
			lastNews.put(village.id, new LastNews(withReport(current.village(), report), report.tick()));
		}
	}

	private static Village withReport(Village base, Report report) {
		Village copy = base.copy();
		copy.food = report.food();
		copy.stockpile = Stockpile.restore(copy.stockpile.capacity(), report.goods());
		return copy;
	}

	public TownReport inspect(CivWorldState state, Village village, Optional<Vec3d> player) {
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
