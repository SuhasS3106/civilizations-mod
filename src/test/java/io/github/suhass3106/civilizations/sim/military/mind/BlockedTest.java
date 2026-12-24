package io.github.suhass3106.civilizations.sim.military.mind;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.mind.Blocked.Answer;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.PathState;
import io.github.suhass3106.civilizations.sim.military.mind.SoldierView.Way;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BlockedTest {
	private static final Vec3d FAR = new Vec3d(20, 0, 0);

	private static Optional<Answer> answer(Way way, boolean otherEnemies, boolean archer) {
		return Blocked.cause(way, otherEnemies).map(cause -> Blocked.answer(cause, archer));
	}

	private static Way way(PathState path, int slot) {
		return new Way(path, slot, 4, false, false, false, false, true);
	}

	@Test
	void friendInTheWayGivesADifferentSlot() {
		Way way = new Way(PathState.GOOD, 0, 4, true, false, false, false, true);
		assertEquals(Optional.of(Answer.OTHER_SLOT), answer(way, true, false));
	}

	@Test
	void fullDoorFollowsTheDoorRules() {
		Way way = new Way(PathState.GOOD, 0, 4, true, true, false, false, true);
		assertEquals(Optional.of(Answer.WAIT_AT_DOOR), answer(way, true, false));
	}

	@Test
	void closedSlotGivesADifferentSlot() {
		assertEquals(Optional.of(Answer.OTHER_SLOT), answer(way(PathState.PARTIAL, 0), true, false));
	}

	@Test
	void closedEnemyGivesALineOrADifferentEnemy() {
		assertEquals(Optional.of(Answer.OTHER_ENEMY), answer(way(PathState.PARTIAL, 3), true, false));
		assertEquals(Optional.of(Answer.FIND_A_LINE), answer(way(PathState.NONE, 0), true, true));
	}

	@Test
	void noEnemyCanBeReachedAsksTheSquad() {
		assertEquals(Optional.of(Answer.ASK_SQUAD), answer(way(PathState.NONE, 0), false, false));
	}

	@Test
	void caughtSoldierMakesANewPathOnlyOnce() {
		assertEquals(Optional.of(Answer.NEW_PATH), answer(way(PathState.STUCK, 0), true, false));
		Way again = new Way(PathState.STUCK, 0, 4, false, false, true, false, true);
		assertEquals(Optional.of(Answer.OTHER_ENEMY), answer(again, true, false));
	}

	@Test
	void noWayOutReportsTrapped() {
		Way way = new Way(PathState.NONE, 0, 4, false, false, false, false, false);
		assertEquals(Optional.of(Answer.REPORT_TRAPPED), answer(way, true, false));
	}

	@Test
	void knockbackIsNotBlockedFor20Ticks() {
		Way pushed = new Way(PathState.STUCK, 0, 4, false, false, false, true, true);
		assertEquals(Optional.empty(), answer(pushed, true, false));
	}

	@Test
	void failedGoalWaits200Ticks() {
		FailedGoals<Integer> goals = new FailedGoals<>();
		goals.fail(7, Vec3d.ZERO, FAR, 100);
		assertFalse(goals.mayTry(7, FAR, false, 299));
		assertTrue(goals.mayTry(8, FAR, false, 101));
		assertTrue(goals.mayTry(7, FAR, false, 300));
	}

	@Test
	void movedEnemyPermitsANewTry() {
		FailedGoals<Integer> goals = new FailedGoals<>();
		goals.fail(7, Vec3d.ZERO, FAR, 100);
		assertFalse(goals.mayTry(7, FAR.add(new Vec3d(1, 0, 0)), false, 101));
		assertTrue(goals.mayTry(7, FAR.add(new Vec3d(2, 0, 0)), false, 101));
	}

	@Test
	void flyingEnemyPermitsNoNewTry() {
		FailedGoals<Integer> goals = new FailedGoals<>();
		goals.fail(7, Vec3d.ZERO, FAR, 100);
		assertFalse(goals.mayTry(7, Vec3d.ZERO, true, 299));
	}

	@Test
	void changedBlockNearTheWayPermitsANewTry() {
		FailedGoals<Integer> goals = new FailedGoals<>();
		goals.fail(7, Vec3d.ZERO, FAR, 100);
		goals.blockChanged(new Vec3d(10, 0, 30));
		assertFalse(goals.mayTry(7, FAR, false, 101));
		goals.blockChanged(new Vec3d(10, 0, 3));
		assertTrue(goals.mayTry(7, FAR, false, 101));
	}
}
