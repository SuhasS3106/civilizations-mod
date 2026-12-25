package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

public final class Commander {
	public static final long NEAR_TICKS = 100;
	public static final long FAR_TICKS = 1200;
	public static final double HOPELESS = 0.15;
	public static final double FAILING = 0.2;

	private Commander() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			PlayerPlaces players, long tick, long ticks) {
		for (Army army : state.military.armies) {
			if (army.garrison) {
				continue;
			}
			Optional<Battle> battle = Battles.battleOf(state, army.id);
			if (battle.isEmpty()) {
				if (army.tactic != null && army.tactic.isOfTheCommander()) {
					Strategies.clear(army);
				}
				continue;
			}
			Optional<Kingdom> king = Kingdoms.byId(state, army.kingdomId).filter(k -> commands(k, army, players));
			if (king.isPresent() && isTime(army, battle.get(), tick, ticks)) {
				decide(state, catalog, strategies, king.get(), army, battle.get(), tick);
			}
		}
	}

	private static boolean commands(Kingdom kingdom, Army army, PlayerPlaces players) {
		if (!kingdom.playerRuled()) {
			return true;
		}
		boolean online = kingdom.rulers.stream().anyMatch(ruler -> players.of(ruler).isPresent());
		return !online && (army.tactic == null || army.tactic.isOfTheCommander());
	}

	private static boolean isTime(Army army, Battle battle, long tick, long ticks) {
		return army.tactic == null || Math.floorMod(tick, battle.near ? NEAR_TICKS : FAR_TICKS) < ticks;
	}

	private static void decide(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			Kingdom king, Army army, Battle battle, long tick) {
		KnownBattlefield known = KnownBattlefield.of(state, battle, army, catalog);
		if (!king.playerRuled() && known.chance() < HOPELESS) {
			retreat(king, army, tick);
			return;
		}
		Strategy now = strategies.get(army.strategyId);
		if (now != null && army.tactic != null && !fails(now, army.tactic, known)) {
			return;
		}
		Personality personality = king.playerRuled() ? Personality.DEFENSIVE : king.personality;
		best(state, strategies, personality, army, known).ifPresent(strategy -> {
			if (Strategies.select(state, catalog, strategy, army, tick).isEmpty()) {
				army.tactic = army.tactic.withChance(known.chance());
			}
		});
	}

	private static boolean fails(Strategy strategy, Tactic tactic, KnownBattlefield known) {
		return known.chance() < tactic.chance() - FAILING || strategy.appeal().waits() && !known.enemyAdvances();
	}

	public static Optional<Strategy> best(CivWorldState state, Map<String, Strategy> strategies,
			Personality personality, Army army, KnownBattlefield known) {
		return strategies.values().stream()
			.filter(strategy -> !strategy.id().equals(army.strategyId))
			.filter(strategy -> !strategy.appeal().equals(Appeal.NONE))
			.filter(strategy -> known.enemyAdvances() || !strategy.appeal().waits())
			.filter(strategy -> strategy.topic().equals(Strategy.NO_TOPIC)
				|| Research.finished(state, army.kingdomId).contains(strategy.topic()))
			.max(Comparator.comparingDouble((Strategy strategy) -> strategy.appeal().score(personality, known))
				.thenComparing(Strategy::id));
	}

	private static void retreat(Kingdom king, Army army, long tick) {
		Strategies.clear(army);
		army.march = null;
		army.squads.forEach(squad -> squad.order = Order.of(Order.RETREAT,
			new OrderTarget.Place(BattlefieldView.place(squad)), Order.Giver.king(king.id), tick));
	}
}
