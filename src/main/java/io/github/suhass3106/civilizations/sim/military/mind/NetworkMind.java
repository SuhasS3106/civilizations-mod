package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.brain.Brain;
import io.github.suhass3106.civilizations.sim.military.brain.Look;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Foe;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public record NetworkMind(RuleMind rules, Brain brain, Around around, Optional<ActionKind> choice)
		implements SoldierMind {
	private static final double STEP_BACK = 7;
	private static final double SIDE_STEP = 2;

	public record Around(Senses senses, boolean strict, boolean inCover, Optional<Vec3d> cover,
			Optional<Vec3d> weakestFriend) {
	}

	public ActionKind choose(SoldierView view) {
		Set<ActionKind> permitted = permitted(view);
		return choice.filter(permitted::contains).orElseGet(() -> brain.choose(around.senses, permitted));
	}

	public NetworkMind with(ActionKind chosen) {
		return new NetworkMind(rules, brain, around, Optional.of(chosen));
	}

	@Override
	public SoldierAction decide(SoldierView view, SquadPlan plan) {
		Optional<SoldierAction> fixed = rules.withoutChoice(view, plan);
		if (fixed.isPresent()) {
			return fixed.get();
		}
		Optional<Foe> nearest = view.nearest();
		return nearest.isEmpty() ? rules.decide(view, plan) : carryOut(view, plan, nearest.get());
	}

	private SoldierAction carryOut(SoldierView view, SquadPlan plan, Foe foe) {
		return switch (choose(view)) {
			case HOLD -> rules.hold(view, plan);
			case ATTACK -> rules.attack(view, plan);
			case BLOCK -> new SoldierAction.RaiseShield();
			case DODGE -> new SoldierAction.GoToPlace(sideStep(view, foe));
			case COVER -> around.inCover ? new SoldierAction.Watch(Formations.yaw(view.position(), foe.place()))
				: new SoldierAction.GoToPlace(around.cover.orElseThrow());
			case BACK -> new SoldierAction.FallBack(RuleMind.stepBack(view, foe, STEP_BACK));
			case HELP -> help(view).orElseGet(() -> rules.attack(view, plan));
		};
	}

	private Set<ActionKind> permitted(SoldierView view) {
		Set<ActionKind> permitted = EnumSet.of(ActionKind.HOLD, ActionKind.ATTACK, ActionKind.DODGE);
		boolean canStrike = view.arms().ready() && view.claimed().filter(Foe::inReach).isPresent();
		if (view.arms().shield() && !canStrike) {
			permitted.add(ActionKind.BLOCK);
		}
		if (brain.level().knowsTheGround() && (around.inCover || around.cover.isPresent())) {
			permitted.add(ActionKind.COVER);
		}
		if (!around.strict && view.way().wayBack() && (!view.arms().archer() || mustKeepDistance())) {
			permitted.add(ActionKind.BACK);
		}
		if (around.weakestFriend.isPresent()) {
			permitted.add(ActionKind.HELP);
		}
		return permitted;
	}

	private boolean mustKeepDistance() {
		return around.senses.foes().stream().findFirst()
			.filter(foe -> Math.max(foe.reach(), foe.distance()) * Look.FAR <= Look.SHOOTER_BACKS_AWAY).isPresent();
	}

	private static Vec3d sideStep(SoldierView view, Foe foe) {
		Vec3d way = foe.place().subtract(view.position());
		Vec3d flat = new Vec3d(-way.z(), 0, way.x()).normalize();
		return view.position().add(flat.scale(SIDE_STEP));
	}

	private Optional<SoldierAction> help(SoldierView view) {
		return around.weakestFriend.flatMap(friend -> view.foes().stream()
				.filter(view::mayAttack)
				.min(Comparator.comparingDouble(foe -> foe.place().subtract(friend).length())))
			.filter(foe -> foe.free() && (view.claim().isEmpty() || view.claim().getAsInt() != foe.id()))
			.map(foe -> new SoldierAction.TakeClaim(foe.id()));
	}
}
