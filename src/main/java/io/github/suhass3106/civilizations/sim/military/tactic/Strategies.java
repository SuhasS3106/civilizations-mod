package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Morale.MoraleInput;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.air.KingAir;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.military.tactic.Tactic.Part;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class Strategies {
	public static final String LOCKED = "strategy_locked";
	public static final String AROUND = "around";
	private static final double SIDE_DISTANCE = 24;
	private static final double BACK_DISTANCE = 20;
	private static final double NEW_TARGET = 6;
	private static final double AT_PLACE = 6;
	private static final double SLOWEST_WALK = 0.15;
	private static final int FOLLOW_TICKS = 40;

	public record SquadOrder(int squadId, Order order) {
	}

	private Strategies() {
	}

	public static Optional<String> select(CivWorldState state, MilitaryCatalog catalog, Strategy strategy, Army army) {
		return select(state, catalog, strategy, army, state.lastTick);
	}

	static Optional<String> select(CivWorldState state, MilitaryCatalog catalog, Strategy strategy, Army army,
			long tick) {
		boolean known = strategy.topic().equals(Strategy.NO_TOPIC)
			|| Research.finished(state, army.kingdomId).contains(strategy.topic());
		if (!known) {
			return Optional.of(LOCKED);
		}
		Map<Integer, Part> parts = new TreeMap<>();
		Map<Integer, String> groups = Groups.divide(army.squads, strategy.groups(), catalog);
		army.squads.forEach(squad -> parts.put(squad.id,
			new Part(groups.get(squad.id), 0, tick, BattlefieldView.place(squad))));
		army.strategyId = strategy.id();
		army.tactic = new Tactic(tick, parts);
		if (!strategy.plan().isEmpty()) {
			army.tactic = army.tactic.with(PlanProgress.start(tick));
		}
		return Optional.empty();
	}

	public static void clear(Army army) {
		army.strategyId = Army.NO_STRATEGY;
		army.tactic = null;
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies, long tick,
			long ticks) {
		for (Army army : state.military.armies) {
			if (army.tactic == null || Math.floorMod(tick, reaction(army, ticks)) >= ticks) {
				continue;
			}
			Strategy strategy = strategies.get(army.strategyId);
			BattlefieldView view = BattlefieldView.of(state, army, catalog);
			if (strategy == null || view.enemies().isEmpty()) {
				continue;
			}
			boolean flies = army.tactic.progress().filter(now -> !now.failed()).filter(now -> !strategy.plan().isEmpty()
				&& now.of(strategy.plan()).tasksByCapability().containsKey(Groups.AIRCRAFT)).isPresent();
			if (flies) {
				KingAir.support(state, catalog, army.kingdomId, view.battle().orElseThrow(), tick);
			}
			for (SquadOrder given : step(strategy, army, view, tick)) {
				army.squads.stream().filter(squad -> squad.id == given.squadId()).forEach(squad -> squad.order = given.order());
			}
		}
	}

	private static long reaction(Army army, long ticks) {
		return Math.max(ticks, Generals.reactionTicks(Generals.experience(army)));
	}

	public static List<SquadOrder> step(Strategy strategy, Army army, BattlefieldView view, long tick) {
		if (!strategy.plan().isEmpty()) {
			follow(strategy.plan(), army, view, tick);
		}
		Map<Integer, Part> parts = new TreeMap<>();
		Map<Integer, Order> orders = new TreeMap<>();
		for (Squad squad : army.squads) {
			Part part = army.tactic.parts().get(squad.id);
			if (part == null || isTaken(squad, army.tactic)) {
				continue;
			}
			if (squad.members.isEmpty() || squad.broken() || isHelping(squad, view)) {
				parts.put(squad.id, part);
				continue;
			}
			List<StrategyStep> steps = steps(strategy, army.tactic, part.group());
			if (part.step() < steps.size() - 1 && isMet(steps.get(part.step()), part, squad, view, tick)) {
				surprise(steps.get(part.step()), steps.get(part.step() + 1), view);
				part = part.next(tick);
			}
			parts.put(squad.id, part);
			String action = steps.isEmpty() ? StrategyStep.HOLD : steps.get(Math.min(part.step(), steps.size() - 1)).action();
			boolean staysBehind = Artillery.is(view.catalog(), squad) && !part.group().equals(Groups.VEHICLES);
			Order order = staysBehind ? Artillery.order(squad, view, army.kingdomId, tick)
				: order(action, part, squad, view, army.kingdomId, tick);
			if (isNew(squad.order, order)) {
				orders.put(squad.id, order);
			}
		}
		army.tactic = army.tactic.with(parts);
		return orders.entrySet().stream().map(e -> new SquadOrder(e.getKey(), e.getValue())).toList();
	}

	private static void follow(BattlePlan plan, Army army, BattlefieldView view, long tick) {
		PlanProgress progress = army.tactic.progress().orElseGet(() -> PlanProgress.start(tick));
		Map<Integer, Part> now = army.tactic.parts();
		Map<Integer, Part> able = new TreeMap<>();
		army.squads.stream()
			.filter(squad -> !squad.members.isEmpty() && !squad.broken() && !isTaken(squad, army.tactic))
			.filter(squad -> now.containsKey(squad.id))
			.forEach(squad -> able.put(squad.id, now.get(squad.id)));
		switch (progress.advance(plan, view, able, tick)) {
			case FAILED -> army.tactic = army.tactic.with(progress.asFailed());
			case NEXT -> {
				PlanProgress next = progress.next(tick);
				able.values().stream().map(Part::group).distinct().forEach(group ->
					surprise(step(progress.of(plan), group), step(next.of(plan), group), view));
				Map<Integer, Part> parts = new TreeMap<>();
				army.squads.stream().filter(squad -> now.containsKey(squad.id)).forEach(squad ->
					parts.put(squad.id, new Part(now.get(squad.id).group(), 0, tick, BattlefieldView.place(squad))));
				army.tactic = army.tactic.with(next).with(parts);
			}
			default -> army.tactic = army.tactic.with(progress);
		}
	}

	private static StrategyStep step(PlanPhase phase, String group) {
		return new StrategyStep(group, phase.task(group), Condition.FOREVER);
	}

	private static List<StrategyStep> steps(Strategy strategy, Tactic tactic, String group) {
		if (strategy.plan().isEmpty()) {
			return strategy.stepsOf(group);
		}
		return List.of(tactic.hasFailed() ? new StrategyStep(group, StrategyStep.HOLD, Condition.FOREVER)
			: step(tactic.progress().orElseThrow().of(strategy.plan()), group));
	}

	private static boolean isHelping(Squad squad, BattlefieldView view) {
		return squad.crafts.isEmpty() && view.battle().isPresent()
			&& HelpRequests.answeredBy(view.battle().get(), squad.id).isPresent();
	}

	private static boolean isTaken(Squad squad, Tactic tactic) {
		return squad.order.giver().player().isPresent() && squad.order.tick() > tactic.startTick();
	}

	private static void surprise(StrategyStep done, StrategyStep next, BattlefieldView view) {
		boolean fromTheSide = done.action().equals(StrategyStep.GO_TO_THE_SIDE) && next.action().equals(StrategyStep.ATTACK);
		if (fromTheSide) {
			view.enemies().forEach(enemy -> Morale.apply(enemy,
				new MoraleInput(0, false, true, false, false, enemy.order.type().equals(Order.HOLD), 1)));
		}
	}

	private static boolean isMet(StrategyStep step, Part part, Squad squad, BattlefieldView view, long tick) {
		Condition until = step.until();
		return switch (until.kind()) {
			case Condition.ENEMY_NEAR -> view.distance(squad) <= until.value();
			case Condition.ENEMY_FOLLOWS ->
				tick - part.sinceTick() >= FOLLOW_TICKS && view.distance(squad) <= until.value();
			case Condition.ARRIVED -> hasArrived(target(step.action(), part, squad, view), part, squad, tick);
			case Condition.FRIENDS_FIGHT -> view.friends().stream()
				.anyMatch(friend -> friend != squad && friend.report.state() == SquadReport.State.FIGHTING);
			case Condition.MORALE_BELOW -> squad.morale < until.value();
			case Condition.TICKS -> tick - part.sinceTick() >= until.value();
			default -> false;
		};
	}

	static boolean isAtItsPlace(String action, Part part, Squad squad, BattlefieldView view, long tick) {
		return hasArrived(target(action, part, squad, view), part, squad, tick);
	}

	private static boolean hasArrived(Vec3d target, Part part, Squad squad, long tick) {
		boolean near = BattlefieldView.place(squad).subtract(target).horizontalLength() <= AT_PLACE;
		return near || tick - part.sinceTick() >= part.start().subtract(target).horizontalLength() / SLOWEST_WALK;
	}

	private static Vec3d target(String action, Part part, Squad squad, BattlefieldView view) {
		Vec3d enemy = view.middleOfTheEnemy();
		Vec3d apart = part.start().subtract(enemy);
		Vec3d away = new Vec3d(apart.x(), 0, apart.z()).normalize();
		return switch (action) {
			case StrategyStep.ATTACK -> view.nearest(BattlefieldView.place(squad)).map(BattlefieldView::place).orElse(enemy);
			case StrategyStep.CHARGE -> view.weakest().map(BattlefieldView::place).orElse(enemy);
			case StrategyStep.GO_TO_THE_SIDE -> enemy.add(new Vec3d(-away.z(), 0, away.x()).scale(SIDE_DISTANCE));
			case StrategyStep.GO_BACK -> part.start().add(away.scale(BACK_DISTANCE));
			default -> part.start();
		};
	}

	private static Order order(String action, Part part, Squad squad, BattlefieldView view, int kingdomId, long tick) {
		OrderTarget target = new OrderTarget.Place(target(action, part, squad, view));
		String type = switch (action) {
			case StrategyStep.ATTACK, StrategyStep.CHARGE -> Order.ATTACK;
			case StrategyStep.GO_TO_THE_SIDE, StrategyStep.GO_BACK -> Order.MOVE;
			default -> Order.HOLD;
		};
		String formation = action.equals(StrategyStep.GO_TO_THE_SIDE) ? AROUND : Formations.LINE;
		Order.Limits limits = action.equals(StrategyStep.HIDE)
			? new Order.Limits(squad.order.limits().retreatMorale(), squad.order.limits().minimumFuel(), Order.Fire.NEVER)
			: Order.Limits.NORMAL;
		return new Order(type, target, formation, limits, Order.Giver.king(kingdomId), tick);
	}

	private static boolean isNew(Order now, Order wanted) {
		if (!now.type().equals(wanted.type()) || !now.formation().equals(wanted.formation())
				|| !now.limits().equals(wanted.limits())) {
			return true;
		}
		return !(now.target() instanceof OrderTarget.Place old && wanted.target() instanceof OrderTarget.Place place
			&& old.position().subtract(place.position()).horizontalLength() < NEW_TARGET);
	}
}
