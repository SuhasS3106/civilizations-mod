package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NearWorkTest {
	@Test
	void assignsInBacklogOrderToLowestIds() {
		NearWork work = new NearWork();
		Map<Integer, Integer> result = work.assign(List.of(5, 3), 4, 0, i -> false);
		assertEquals(Map.of(3, 0, 5, 1), result);
		assertEquals(2, work.claims().size());
	}

	@Test
	void readyIsPrefixOnly() {
		NearWork work = new NearWork();
		work.assign(List.of(3, 5), 4, 0, i -> false);
		work.reached(5);
		assertEquals(0, work.ready(0, 300));
		work.reached(3);
		assertEquals(2, work.ready(0, 300));
	}

	@Test
	void reachedMarksOnlyTheCurrentClaim() {
		NearWork work = new NearWork();
		work.assign(List.of(3), 4, 0, i -> false);
		work.assign(List.of(3), 4, 0, i -> false);
		work.reached(3);
		assertEquals(0, work.ready(0, 300));
		assertEquals(2, work.ready(300, 300));
		assertEquals(false, work.claims().get(0).reached());
		assertEquals(true, work.claims().get(1).reached());
	}

	@Test
	void graceForcesTheItem() {
		NearWork work = new NearWork();
		work.assign(List.of(3), 1, 100, i -> false);
		assertEquals(0, work.ready(399, 300));
		assertEquals(1, work.ready(400, 300));
	}

	@Test
	void doneItemsNeedNoBuilder() {
		NearWork work = new NearWork();
		work.assign(List.of(), 2, 0, i -> i == 0);
		assertEquals(1, work.claims().size());
		assertEquals(NearWork.NOBODY, work.claims().get(0).citizenId());
		assertEquals(1, work.ready(0, 300));
	}

	@Test
	void appliedFreesBuilders() {
		NearWork work = new NearWork();
		work.assign(List.of(3, 5), 4, 0, i -> false);
		work.reached(3);
		work.reached(5);
		assertEquals(2, work.ready(0, 300));
		assertEquals(List.of(3, 5), work.applied(2));
		assertEquals(0, work.claims().size());
		assertEquals(Map.of(3, 0), work.assign(List.of(3), 4, 1, i -> false));
	}

	@Test
	void neverClaimsBeyondBacklog() {
		NearWork work = new NearWork();
		work.assign(List.of(1, 2, 3), 1, 0, i -> false);
		assertEquals(1, work.claims().size());
	}

	@Test
	void largeBacklogUsesCatchUpGrace() {
		assertEquals(10, NearWork.graceTicks(65, 64, 300, 10));
		assertEquals(300, NearWork.graceTicks(64, 64, 300, 10));
	}

	@Test
	void extendGraceRefreshesUpToCap() {
		NearWork work = new NearWork();
		work.assign(List.of(3), 1, 100, i -> false);
		work.extendGrace(3, 250, 300, 600);
		assertEquals(0, work.ready(549, 300));
		work.extendGrace(3, 500, 300, 600);
		assertEquals(0, work.ready(699, 300));
		assertEquals(1, work.ready(700, 300));
	}

	@Test
	void releaseUnblocksPrefixWithoutShiftingClaims() {
		NearWork work = new NearWork();
		work.assign(List.of(3, 5), 4, 0, i -> false);
		work.reached(5);
		assertEquals(0, work.ready(0, 300));
		work.release(3);
		assertEquals(NearWork.NOBODY, work.claims().get(0).citizenId());
		assertEquals(2, work.ready(0, 300));
		assertEquals(List.of(5), work.applied(2));
	}
}
