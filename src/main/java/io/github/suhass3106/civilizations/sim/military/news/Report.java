package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public record Report(int villageId, long tick, Map<String, Long> goods, long food, int citizens, int soldiers) {
	public Report {
		goods = Collections.unmodifiableMap(new TreeMap<>(goods));
	}

	public static Report of(Village village, long tick) {
		return new Report(village.id, tick, village.stockpile.counts(), (long) village.food,
			(int) village.citizens.stream().filter(citizen -> !citizen.dead).count(),
			(int) village.citizens.stream().filter(Citizen::soldier).count());
	}
}
