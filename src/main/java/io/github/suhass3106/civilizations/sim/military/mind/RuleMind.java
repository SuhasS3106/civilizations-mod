package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Foe;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class RuleMind implements SoldierMind {
	public static final double SHOT_RANGE = 16;
	public static final double TOO_NEAR = 6;
	public static final double BLAST_DISTANCE = 7;
	private static final double SHOT_PLACE_PART = 13.0 / 16;
	private static final double SIDE_STEP = 2;
	private static final double AT_PLACE = 1.5;

	@Override
	public SoldierAction decide(SoldierView view, SquadPlan plan) {
		return withoutChoice(view, plan)
			.or(() -> strike(view))
			.or(() -> giveGround(view))
			.orElseGet(() -> fight(view, plan));
	}

	Optional<SoldierAction> withoutChoice(SoldierView view, SquadPlan plan) {
		if (view.inDanger()) {
			return Optional.of(new SoldierAction.GetOut());
		}
		if (plan.goesBack(view.id()) && view.way().wayBack()) {
			return Optional.of(new SoldierAction.FallBack(plan.retreat()));
		}
		return avoidBlast(view);
	}

	SoldierAction attack(SoldierView view, SquadPlan plan) {
		return strike(view).orElseGet(() -> fight(view, plan));
	}

	SoldierAction hold(SoldierView view, SquadPlan plan) {
		return goToPlace(view, plan).orElseGet(() -> rest(view));
	}

	private static SoldierAction fight(SoldierView view, SquadPlan plan) {
		return followClaim(view)
			.or(() -> takeClaim(view))
			.or(() -> solveBlock(view, plan))
			.or(() -> goToPlace(view, plan))
			.orElseGet(() -> rest(view));
	}

	private static Optional<SoldierAction> avoidBlast(SoldierView view) {
		return view.arms().archer() ? Optional.empty() : backAwayFrom(view, view.foes().stream().filter(Foe::explodes), BLAST_DISTANCE);
	}

	private static Optional<SoldierAction> giveGround(SoldierView view) {
		return view.arms().archer() && !view.arms().bayonet() ? backAwayFrom(view, view.foes().stream(), TOO_NEAR)
			: Optional.empty();
	}

	private static Optional<SoldierAction> backAwayFrom(SoldierView view, Stream<Foe> foes, double distance) {
		if (!view.way().wayBack()) {
			return Optional.empty();
		}
		return foes.filter(foe -> view.distance(foe) < distance)
			.min(Comparator.comparingDouble(view::distance))
			.map(foe -> new SoldierAction.FallBack(stepBack(view, foe, distance)));
	}

	static Vec3d stepBack(SoldierView view, Foe foe, double distance) {
		return view.position().add(flat(view.position().subtract(foe.place())).scale(distance));
	}

	private static Vec3d flat(Vec3d way) {
		return new Vec3d(way.x(), 0, way.z()).normalize();
	}

	private static Optional<SoldierAction> strike(SoldierView view) {
		if (view.arms().bayonet() && view.foes().stream().anyMatch(foe -> foe.inReach() && view.mayAttack(foe))) {
			return view.arms().bayonetReady() ? hit(view) : Optional.empty();
		}
		if (view.arms().mayThrow() && view.claimed().isPresent()) {
			return view.claimed().map(foe -> new SoldierAction.Throw(foe.id()));
		}
		if (!view.arms().ready()) {
			return Optional.empty();
		}
		Optional<SoldierAction> shot = view.claimed()
			.filter(foe -> canShoot(view, foe) && !view.friendInFront())
			.map(foe -> new SoldierAction.Shoot(foe.id()));
		return shot.or(() -> hit(view));
	}

	private static Optional<SoldierAction> hit(SoldierView view) {
		return view.claimed().filter(Foe::inReach).filter(view::mayAttack)
			.or(() -> view.foes().stream()
				.filter(foe -> foe.inReach() && view.mayAttack(foe))
				.min(Comparator.comparingDouble(view::distance)))
			.map(foe -> new SoldierAction.Hit(foe.id()));
	}

	private static boolean canShoot(SoldierView view, Foe foe) {
		return view.arms().archer() && view.lineToTarget() && view.distance(foe) <= view.arms().range();
	}

	private static Optional<SoldierAction> followClaim(SoldierView view) {
		Optional<Foe> claimed = view.claimed().filter(view::mayAttack);
		if (claimed.isEmpty()) {
			return Optional.empty();
		}
		Foe foe = claimed.get();
		if (canShoot(view, foe)) {
			return Optional.of(view.friendInFront() ? stepAside(view, foe) : new SoldierAction.Watch(yawTo(view, foe)));
		}
		if (foe.inReach()) {
			return Optional.of(waitForWeapon(view, foe));
		}
		return Blocked.cause(view.way(), true).isPresent()
			? Optional.empty()
			: Optional.of(new SoldierAction.GoToSlot(foe.id(), view.way().slot()));
	}

	private static SoldierAction waitForWeapon(SoldierView view, Foe foe) {
		return view.arms().shield() ? new SoldierAction.RaiseShield() : new SoldierAction.Watch(yawTo(view, foe));
	}

	private static SoldierAction stepAside(SoldierView view, Foe foe) {
		Vec3d way = flat(foe.place().subtract(view.position()));
		int side = view.id().citizenId() % 2 == 0 ? 1 : -1;
		return new SoldierAction.GoToPlace(view.position().add(new Vec3d(-way.z(), 0, way.x()).scale(side * SIDE_STEP)));
	}

	private static double yawTo(SoldierView view, Foe foe) {
		return Formations.yaw(view.position(), foe.place());
	}

	private static Optional<SoldierAction> takeClaim(SoldierView view) {
		return view.claimed().isPresent() ? Optional.empty() : freeFoe(view);
	}

	private static Optional<SoldierAction> freeFoe(SoldierView view) {
		return view.foes().stream()
			.filter(foe -> foe.free() && view.mayAttack(foe))
			.filter(foe -> view.claim().isEmpty() || foe.id() != view.claim().getAsInt())
			.min(Comparator.comparingDouble(view::distance))
			.map(foe -> new SoldierAction.TakeClaim(foe.id()));
	}

	private static Optional<SoldierAction> solveBlock(SoldierView view, SquadPlan plan) {
		Optional<SoldierAction> other = freeFoe(view);
		return Blocked.cause(view.way(), other.isPresent())
			.flatMap(cause -> answer(Blocked.answer(cause, view.arms().archer()), view, plan, other));
	}

	private static Optional<SoldierAction> answer(Blocked.Answer answer, SoldierView view, SquadPlan plan,
			Optional<SoldierAction> other) {
		return switch (answer) {
			case REPORT_TRAPPED -> Optional.of(new SoldierAction.ReportTrapped());
			case WAIT_AT_DOOR -> Optional.of(new SoldierAction.Watch(view.yaw()));
			case OTHER_ENEMY -> other;
			case ASK_SQUAD -> Optional.empty();
			case OTHER_SLOT -> goToSlot(view, (view.way().slot() + 1) % Math.max(1, view.way().slots()));
			case NEW_PATH -> goToSlot(view, view.way().slot()).or(() -> goToPlace(view, plan));
			case FIND_A_LINE -> view.claimed().map(foe -> findLine(view, foe));
		};
	}

	private static Optional<SoldierAction> goToSlot(SoldierView view, int slot) {
		return view.claimed().map(foe -> new SoldierAction.GoToSlot(foe.id(), slot));
	}

	private static SoldierAction findLine(SoldierView view, Foe foe) {
		if (view.distance(foe) <= view.arms().range()) {
			return stepAside(view, foe);
		}
		Vec3d way = flat(view.position().subtract(foe.place()));
		return new SoldierAction.GoToPlace(foe.place().add(way.scale(view.arms().range() * SHOT_PLACE_PART)));
	}

	private static Optional<SoldierAction> goToPlace(SoldierView view, SquadPlan plan) {
		return Optional.ofNullable(plan.places().get(view.id()))
			.filter(place -> place.subtract(view.position()).horizontalLength() > AT_PLACE)
			.map(place -> patrols(view, plan) ? new SoldierAction.Patrol(place) : new SoldierAction.GoToPlace(place));
	}

	private static boolean patrols(SoldierView view, SquadPlan plan) {
		return view.foes().isEmpty() && plan.order().type().equals(Order.PATROL);
	}

	private static SoldierAction rest(SoldierView view) {
		return new SoldierAction.Watch(view.nearest().map(foe -> yawTo(view, foe)).orElse(view.yaw()));
	}
}
