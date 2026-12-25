package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

public final class KnownVillages {
	private record LastNews(Village village, long tick) {
	}

	private final Map<Integer, LastNews> lastNews = new HashMap<>();

	public void update(CivWorldState state) {
		Set<Integer> cutOff = cutOff(state);
		lastNews.keySet().retainAll(cutOff);
		cutOff.stream().filter(id -> !lastNews.containsKey(id)).forEach(id -> Villages.byId(state, id)
			.ifPresent(village -> lastNews.put(id, new LastNews(village.copy(), state.lastTick))));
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
