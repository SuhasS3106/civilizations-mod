package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer.Term;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class KingPeace {
	public static final int LOSES_AT = 40;
	public static final int TIRED_AFTER_DAYS = 30;
	public static final int TIRED_OF_A_LATER_ERA_AFTER_DAYS = 5;
	public static final String OFFERED = "peace_offered";
	private static final long DAY = Simulation.DAY_TICKS;
	private static final long CROWNS_FOR_A_POINT = 20;

	private KingPeace() {
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog, long day) {
		for (War war : List.copyOf(state.military.wars)) {
			if (!askFor(state, catalog, war, war.attackers, war.defenders, day)) {
				askFor(state, catalog, war, war.defenders, war.attackers, day);
			}
		}
	}

	private static boolean askFor(CivWorldState state, MilitaryCatalog catalog, War war, Set<Integer> own,
			Set<Integer> enemies, long day) {
		Optional<Kingdom> king = own.stream().flatMap(id -> Kingdoms.byId(state, id).stream()).findFirst();
		Optional<Kingdom> enemy = enemies.stream().flatMap(id -> Kingdoms.byId(state, id).stream()).findFirst();
		if (king.isEmpty() || enemy.isEmpty() || king.get().playerRuled() || !wantsPeace(catalog, war, king.get(), enemy.get(), day)
				|| state.military.records.offers.stream().anyMatch(o -> o.warId() == war.id && o.from() == king.get().id)) {
			return false;
		}
		Peace.Result result = Peace.offer(state, offer(state, war, king.get(), enemy.get()), day);
		if (result == Peace.Result.SENT) {
			enemy.get().rulers.forEach(ruler -> enemy.get().pendingNotices.add(
				new NewsNotice(ruler, state.lastTick, OFFERED, List.of(king.get().name)).text()));
		}
		return result == Peace.Result.ACCEPTED;
	}

	private static boolean wantsPeace(MilitaryCatalog catalog, War war, Kingdom king, Kingdom enemy, long day) {
		int patience = KingWar.isOfALaterEra(catalog, enemy, king) ? TIRED_OF_A_LATER_ERA_AFTER_DAYS : TIRED_AFTER_DAYS;
		boolean tired = day - war.startTick / DAY >= patience && WarScore.of(war, king.id) == 0;
		return tired || WarScore.of(war, enemy.id) >= LOSES_AT;
	}

	private static PeaceOffer offer(CivWorldState state, War war, Kingdom king, Kingdom enemy) {
		long balance = WarChest.balance(state, king.id)
			+ Villages.byId(state, king.capitalId).map(v -> v.treasury.balance()).orElse(0L);
		long crowns = Math.min(balance, WarScore.of(war, enemy.id) * CROWNS_FOR_A_POINT);
		return new PeaceOffer(war.id, king.id, enemy.id, king.id, crowns > 0 ? List.of(Term.crowns(crowns)) : List.of());
	}
}
