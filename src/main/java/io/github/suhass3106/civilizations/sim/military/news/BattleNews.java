package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.battle.BattleReport;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.List;

public final class BattleNews {
	public static final String STARTED = "battle_started";
	public static final String WON = "battle_won";
	public static final String LOST = "battle_lost";
	public static final String NO_WINNER = "battle_no_winner";

	private BattleNews() {
	}

	public static void started(CivWorldState state, MilitaryCatalog catalog, Battle battle, long tick) {
		tell(state, catalog, battle, tick, STARTED, STARTED);
	}

	public static void ended(CivWorldState state, MilitaryCatalog catalog, Battle battle, BattleReport report, long tick) {
		if (report.winnerSide() == BattleReport.NOBODY) {
			tell(state, catalog, battle, tick, NO_WINNER, NO_WINNER);
		} else {
			tell(state, catalog, battle, tick, report.winnerSide() == 0 ? WON : LOST, report.winnerSide() == 0 ? LOST : WON);
		}
	}

	private static void tell(CivWorldState state, MilitaryCatalog catalog, Battle battle, long tick, String first,
			String second) {
		tell(state, catalog, battle, 0, tick, first);
		tell(state, catalog, battle, 1, tick, second);
	}

	private static void tell(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, long tick,
			String event) {
		String enemy = kingdoms(state, battle.sides.get(1 - side)).stream()
			.flatMap(id -> Kingdoms.byId(state, id).stream()).map(kingdom -> kingdom.name).findFirst().orElse("");
		List<String> words = List.of(enemy, Long.toString(Math.round(battle.place.x())),
			Long.toString(Math.round(battle.place.z())));
		for (int kingdomId : kingdoms(state, battle.sides.get(side))) {
			if (Kingdoms.byId(state, kingdomId).filter(Kingdom::playerRuled).isPresent()) {
				Messages.send(state, catalog, kingdomId, battle.id, battle.place, event, words, tick);
			}
		}
	}

	private static List<Integer> kingdoms(CivWorldState state, BattleSide side) {
		return state.military.armies.stream().filter(army -> side.armyIds().contains(army.id))
			.map(army -> army.kingdomId).distinct().toList();
	}
}
