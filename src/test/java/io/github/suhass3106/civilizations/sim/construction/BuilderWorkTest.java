package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BuilderWorkTest {
	private static WorkItem item(WorkKind kind, int x, int y, int z) {
		return new WorkItem(kind, new Pos(x, y, z), kind == WorkKind.PLACE ? "minecraft:stone" : "minecraft:air", 1);
	}

	private static WorkItem place(int x, int y, int z) {
		return item(WorkKind.PLACE, x, y, z);
	}

	private static List<WorkItem> open(WorkItem... backlog) {
		return OpenWork.of(List.of(backlog)).stream().map(OpenWork.Item::work).toList();
	}

	private static WorkChooser.Builder at(int id, int x, int z) {
		return new WorkChooser.Builder(id, x + 0.5, 65.6, z + 0.5, new Pos(x, 64, z), 4.5);
	}

	private static List<OpenWork.Item> row(int from, int to) {
		List<WorkItem> row = new ArrayList<>();
		for (int x = from; x <= to; x++) {
			row.add(place(x, 64, 0));
		}
		return OpenWork.of(row);
	}

	@Test
	void everyBlockOfOneLayerIsOpen() {
		assertEquals(3, open(place(0, 64, 0), place(5, 64, 0), place(9, 64, 0)).size());
	}

	@Test
	void aHigherBlockWaitsForTheBlocksAroundItsColumn() {
		WorkItem low = place(0, 64, 0);
		WorkItem beside = place(1, 65, 0);
		WorkItem away = place(5, 65, 0);
		assertEquals(List.of(low, away), open(low, beside, away));
	}

	@Test
	void anAttachmentWaitsForItsWall() {
		WorkItem wall = place(3, 64, 3);
		WorkItem torch = place(2, 64, 3);
		assertEquals(List.of(wall), open(wall, torch));
	}

	@Test
	void clearedColumnsOpenFromTheTop() {
		WorkItem top = item(WorkKind.CLEAR, 0, 66, 0);
		WorkItem below = item(WorkKind.CLEAR, 0, 65, 0);
		WorkItem neighbour = item(WorkKind.CLEAR, 1, 65, 0);
		assertEquals(List.of(top, neighbour), open(top, below, neighbour));
	}

	@Test
	void theFourthStageStaysClosed() {
		WorkItem far = place(30, 67, 0);
		assertFalse(open(place(0, 64, 0), place(10, 65, 0), place(20, 66, 0), far).contains(far));
	}

	@Test
	void aFailedItemIsFreeForOthersAtOnce() {
		SiteClaims claims = new SiteClaims();
		WorkItem work = place(0, 64, 0);
		claims.claim(1, work);
		assertFalse(claims.available(work, 2, 10));
		claims.giveUp(1, 10);
		assertTrue(claims.available(work, 2, 10));
		assertFalse(claims.available(work, 1, 10 + SiteClaims.RETRY_TICKS - 1));
		assertTrue(claims.available(work, 1, 10 + SiteClaims.RETRY_TICKS));
		assertEquals(1, claims.failures(work));
	}

	@Test
	void postponedWorkIsNotAFailure() {
		SiteClaims claims = new SiteClaims();
		WorkItem work = place(0, 64, 0);
		claims.claim(1, work);
		claims.postpone(1, 50);
		assertFalse(claims.available(work, 1, 49));
		assertEquals(0, claims.failures(work));
	}

	@Test
	void heldWorkIsClosedForEverybody() {
		SiteClaims claims = new SiteClaims();
		WorkItem work = place(0, 64, 0);
		claims.hold(work, 30);
		assertFalse(claims.available(work, 1, 29));
		assertTrue(claims.available(work, 1, 30));
	}

	@Test
	void aClaimEndsWhenItsWorkIsCancelled() {
		SiteClaims claims = new SiteClaims();
		claims.claim(1, place(0, 64, 0));
		claims.claim(2, place(1, 64, 0));
		claims.reached(1);
		assertEquals(List.of(1), claims.releaseMissing(List.of(place(1, 64, 0))));
		assertEquals(Map.of(), claims.reached());
		assertEquals(Optional.of(place(1, 64, 0)), claims.claimOf(2));
	}

	@Test
	void twoBuildersTakeDifferentPartsOfAWall() {
		SiteClaims claims = new SiteClaims();
		List<OpenWork.Item> wall = row(0, 12);
		WorkItem first = WorkChooser.choose(at(1, 6, 3), wall, claims, 0).orElseThrow();
		claims.claim(1, first);
		WorkItem second = WorkChooser.choose(at(2, 6, 4), wall, claims, 0).orElseThrow();
		assertTrue(Math.abs(first.pos().x() - second.pos().x()) >= 3, first + " " + second);
	}

	@Test
	void workInReachComesBeforeWorkThatNeedsAWalk() {
		WorkItem near = place(3, 65, 0);
		WorkItem far = place(12, 64, 0);
		assertEquals(Optional.of(near),
			WorkChooser.choose(at(1, 0, 0), OpenWork.of(List.of(far, near)), new SiteClaims(), 0));
	}

	@Test
	void aBuilderContinuesNextToItsLastBlock() {
		SiteClaims claims = new SiteClaims();
		claims.claim(1, place(4, 64, 0));
		claims.finish(1);
		List<OpenWork.Item> wall = row(0, 8).stream().filter(i -> i.work().pos().x() != 4).toList();
		int next = WorkChooser.choose(at(1, 4, 2), wall, claims, 0).orElseThrow().pos().x();
		assertTrue(next == 3 || next == 5);
	}
}
