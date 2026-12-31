package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import java.util.HashSet;
import java.util.Set;

public final class CutOffNews {
	private CutOffNews() {
	}

	public static void step(CivWorldState state, long tick) {
		Set<Integer> cutOff = cutOff(state);
		state.military.reports.keySet().retainAll(cutOff);
		for (int id : cutOff) {
			Villages.byId(state, id).ifPresent(village ->
				state.military.reports.computeIfAbsent(id, missing -> Report.of(village, tick)));
		}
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
}
