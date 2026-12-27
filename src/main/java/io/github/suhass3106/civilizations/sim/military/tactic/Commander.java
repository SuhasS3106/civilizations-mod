package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarDifficulty;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class Commander {
	public static final long NEAR_TICKS = 100;
	public static final long FAR_TICKS = 1200;
	public static final double HOPELESS = 0.15;
	public static final double FAILING = 0.2;
	public static final double LOWEST_SCORE = 0.2;
	public static final double WEAK = 0.3;

	private Commander() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			PlayerPlaces players, long tick, long ticks) {
		for (Army army : state.military.armies) {
			if (army.garrison || state.military.armiesOfTheLastTest.contains(army.id)) {
				continue;
			}
			Optional<Battle> battle = Battles.battleOf(state, army.id);
			if (battle.isEmpty()) {
				if (army.tactic != null && army.tactic.isOfTheCommander()) {
					Strategies.clear(army);
				}
				continue;
			}
			Optional<Kingdom> king = Kingdoms.byId(state, army.kingdomId).filter(k -> commands(state, k, army, players));
			if (king.isPresent() && isTime(state, king.get(), army, battle.get(), tick, ticks)) {
				decide(state, catalog, strategies, king.get(), army, battle.get(), tick);
			}
		}
	}

	private static boolean commands(CivWorldState state, Kingdom kingdom, Army army, PlayerPlaces players) {
		if (!kingdom.playerRuled()) {
			return true;
		}
		boolean online = Members.players(state, kingdom).stream()
			.anyMatch(player -> players.of(player).isPresent() && Roles.mayOrder(state, player, army));
		return !online && (army.tactic == null || army.tactic.isOfTheCommander());
	}

	private static boolean isTime(CivWorldState state, Kingdom king, Army army, Battle battle, long tick, long ticks) {
		WarDifficulty difficulty = king.playerRuled() ? WarDifficulty.NORMAL : WarDifficulty.of(state);
		long period = battle.near ? difficulty.nearTicks() : difficulty.farTicks();
		return army.tactic == null || army.tactic.hasFailed() || Math.floorMod(tick, period) < ticks;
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
		Optional<Strategy> best = best(state, catalog, strategies, king, personality, army, known);
		if (best.isEmpty() && !king.playerRuled() && known.chance() < WEAK) {
			retreat(king, army, tick);
		} else if (best.isEmpty()) {
			hold(king, army, tick);
		} else if (Strategies.select(state, catalog, best.get(), army, tick).isEmpty()) {
			army.tactic = army.tactic.withChance(known.chance());
		}
	}

	private static boolean fails(Strategy strategy, Tactic tactic, KnownBattlefield known) {
		return tactic.hasFailed() || known.chance() < tactic.chance() - FAILING || strategy.appeal().waits() && !known.enemyAdvances();
	}

	private static Optional<Strategy> best(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			Kingdom king, Personality personality, Army army, KnownBattlefield known) {
		WarDifficulty difficulty = king.playerRuled() ? WarDifficulty.NORMAL : WarDifficulty.of(state);
		List<Strategy> options = ranked(state, catalog, strategies, personality, army, known).toList();
		if (options.isEmpty()) {
			return Optional.empty();
		}
		int index = Math.min(Math.max(0, difficulty.choice() - 1), options.size() - 1);
		return Optional.of(options.get(index));
	}

	public static Optional<Strategy> best(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			Personality personality, Army army, KnownBattlefield known) {
		return ranked(state, catalog, strategies, personality, army, known).findFirst();
	}

	public static Stream<Strategy> ranked(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			Personality personality, Army army, KnownBattlefield known) {
		BattlefieldView view = BattlefieldView.of(state, army, catalog);
		return strategies.values().stream()
			.filter(strategy -> !strategy.id().equals(army.strategyId))
			.filter(strategy -> !strategy.appeal().equals(Appeal.NONE))
			.filter(strategy -> known.enemyAdvances() || !strategy.appeal().waits())
			.filter(strategy -> strategy.topic().equals(Strategy.NO_TOPIC)
				|| Research.finished(state, army.kingdomId).contains(strategy.topic()))
			.filter(strategy -> strategy.plan().isEmpty() || strategy.plan().isPossible(view))
			.filter(strategy -> strategy.appeal().score(personality, known) >= LOWEST_SCORE)
			.sorted(Comparator.comparingDouble((Strategy strategy) -> strategy.appeal().score(personality, known))
				.thenComparing(Strategy::id).reversed());
	}

	private static void hold(Kingdom king, Army army, long tick) {
		Strategies.clear(army);
		army.squads.stream().filter(squad -> squad.order.giver().player().isEmpty()).forEach(squad ->
			squad.order = Order.of(Order.HOLD, new OrderTarget.Place(BattlefieldView.place(squad)),
				Order.Giver.king(king.id), tick));
	}

	private static void retreat(Kingdom king, Army army, long tick) {
		Strategies.clear(army);
		army.march = null;
		army.squads.forEach(squad -> squad.order = Order.of(Order.RETREAT,
			new OrderTarget.Place(BattlefieldView.place(squad)), Order.Giver.king(king.id), tick));
	}
}
