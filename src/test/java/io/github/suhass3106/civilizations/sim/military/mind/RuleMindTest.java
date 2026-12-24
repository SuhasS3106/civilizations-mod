package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.PathState;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RuleMindTest {
	private static final Vec3d HOME = new Vec3d(0, 0, -40);
	private static final Vec3d POST = new Vec3d(10, 0, 0);
	private static final Order HOLD = Order.hold(POST);
	private static final SquadPlan NOTHING = SquadPlan.nothing(HOLD, HOME);
	private static final SquadPlan WITH_PLACE = new SquadPlan(HOLD, Map.of(ViewMaker.ME, POST), Map.of(), HOME,
		Set.of(), Morale.State.STEADY);
	private static final SquadPlan RETREAT = new SquadPlan(HOLD, Map.of(ViewMaker.ME, POST), Map.of(), HOME,
		Set.of(ViewMaker.ME), Morale.State.BROKEN);

	private static SoldierAction decide(ViewMaker view, SquadPlan plan) {
		return new RuleMind().decide(view.make(), plan);
	}

	private static ViewMaker view() {
		return new ViewMaker();
	}

	@Test
	void dangerMeansGetOut() {
		assertInstanceOf(SoldierAction.GetOut.class, decide(view().danger(), NOTHING));
	}

	@Test
	void retreatMeansFallBack() {
		assertEquals(new SoldierAction.FallBack(HOME), decide(view(), RETREAT));
	}

	@Test
	void enemyInReachIsHit() {
		assertEquals(new SoldierAction.Hit(7), decide(view().foe(7, 1.5), NOTHING));
	}

	@Test
	void claimWithAWayIsFollowed() {
		assertEquals(new SoldierAction.GoToSlot(7, 0), decide(view().foe(7, 9).claim(7), NOTHING));
	}

	@Test
	void knownEnemyWithNoClaimIsClaimed() {
		assertEquals(new SoldierAction.TakeClaim(8), decide(view().foe(7, 9).foe(8, 5), NOTHING));
	}

	@Test
	void failedWayUsesTheBlockedRules() {
		assertEquals(new SoldierAction.TakeClaim(8),
			decide(view().foe(7, 5).foe(8, 9).claim(7).path(PathState.NONE), NOTHING));
	}

	@Test
	void orderGivesAPlace() {
		assertEquals(new SoldierAction.GoToPlace(POST), decide(view(), WITH_PLACE));
	}

	@Test
	void nothingToDoMeansWatchOrPatrol() {
		assertInstanceOf(SoldierAction.Watch.class, decide(view(), NOTHING));
		Order patrol = Order.of(Order.PATROL, new OrderTarget.Route(List.of(POST)), Order.Giver.NOBODY, 0);
		SquadPlan plan = new SquadPlan(patrol, Map.of(ViewMaker.ME, POST), Map.of(), HOME, Set.of(), Morale.State.STEADY);
		assertEquals(new SoldierAction.Patrol(POST), decide(view(), plan));
	}

	@Test
	void earlierRowWins() {
		assertInstanceOf(SoldierAction.GetOut.class, decide(view().danger(), RETREAT));
		assertInstanceOf(SoldierAction.FallBack.class, decide(view().foe(7, 1.5), RETREAT));
		assertInstanceOf(SoldierAction.Hit.class, decide(view().foe(7, 1.5).foe(8, 9).claim(8), NOTHING));
		assertInstanceOf(SoldierAction.GoToSlot.class, decide(view().foe(7, 9).foe(8, 4).claim(7), NOTHING));
		assertInstanceOf(SoldierAction.TakeClaim.class, decide(view().foe(7, 9).path(PathState.NONE), NOTHING));
		assertInstanceOf(SoldierAction.ReportTrapped.class,
			decide(view().path(PathState.NONE).noWayBack(), WITH_PLACE));
		assertInstanceOf(SoldierAction.GoToPlace.class, decide(view(), WITH_PLACE));
	}

	@Test
	void cornerWithNoWayBackFights() {
		assertEquals(new SoldierAction.Hit(7), decide(view().foe(7, 1.5).noWayBack(), RETREAT));
	}

	@Test
	void archerShootsAtADistance() {
		assertEquals(new SoldierAction.Shoot(7), decide(view().archer().foe(7, 12).claim(7), NOTHING));
	}

	@Test
	void archerStepsBackAtSixBlocks() {
		SoldierAction action = decide(view().archer().notReady().foe(7, 5).claim(7), NOTHING);
		assertTrue(assertInstanceOf(SoldierAction.FallBack.class, action).to().z() < 0);
		assertInstanceOf(SoldierAction.Watch.class, decide(view().archer().notReady().foe(7, 7).claim(7), NOTHING));
	}

	@Test
	void archerWithAFriendInFrontDoesNotShoot() {
		SoldierAction action = decide(view().archer().friendInFront().foe(7, 12).claim(7), NOTHING);
		assertInstanceOf(SoldierAction.GoToPlace.class, action);
	}

	@Test
	void archerWithNoLineGoesCloser() {
		assertInstanceOf(SoldierAction.GoToSlot.class, decide(view().archer().noLine().foe(7, 12).claim(7), NOTHING));
	}

	@Test
	void onlyArchersAttackCreepers() {
		assertInstanceOf(SoldierAction.FallBack.class, decide(view().creeper(7, 5).claim(7), NOTHING));
		assertInstanceOf(SoldierAction.Watch.class, decide(view().creeper(7, 9).claim(7), NOTHING));
		assertEquals(new SoldierAction.Shoot(7), decide(view().archer().creeper(7, 9).claim(7), NOTHING));
	}

	@Test
	void shieldIsUpWhileTheWeaponWaits() {
		assertInstanceOf(SoldierAction.RaiseShield.class, decide(view().shield().notReady().foe(7, 1.5).claim(7), NOTHING));
	}

	@Test
	void archerThatAimsDoesNotStopASoldierWithAShield() {
		assertInstanceOf(SoldierAction.GoToSlot.class, decide(view().shield().aimedAt().foe(7, 9).claim(7), NOTHING));
	}

	@Test
	void sensesAre48Inputs() {
		assertEquals(Senses.INPUTS, Senses.NONE.inputs().length);
	}
}
