package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConstructionJobTest {
	private static WorkItem item(int x) {
		return new WorkItem(WorkKind.PLACE, new Pos(x, 65, 0), "minecraft:stone", 1);
	}

	static ConstructionJob job(ConstructionJob.Type type, List<WorkItem> items) {
		Building target = new Building(7, Building.HOUSE, 1, new Pos(0, 64, 0), 0, Set.of(new Pos(0, 64, 0)), false, 2, 0);
		return new ConstructionJob(1, type, target, Effects.NONE, items);
	}

	@Test
	void labourMakesItemsDueInOrder() {
		ConstructionJob j = job(ConstructionJob.Type.BUILD, List.of(item(0), item(1), item(2)));
		assertEquals(List.of(item(0), item(1)), j.addLabour(2.5));
		assertFalse(j.done());
		assertEquals(List.of(item(2)), j.addLabour(0.5));
		assertTrue(j.done());
	}

	@Test
	void noLabourNothingDue() {
		ConstructionJob j = job(ConstructionJob.Type.BUILD, List.of(item(0)));
		assertEquals(List.of(), j.addLabour(0));
		assertFalse(j.done());
	}

	@Test
	void emptyJobIsDone() {
		assertTrue(job(ConstructionJob.Type.BUILD, List.of()).done());
	}

	@Test
	void copyIsIndependent() {
		ConstructionJob j = job(ConstructionJob.Type.BUILD, List.of(item(0), item(1)));
		ConstructionJob c = j.copy();
		assertEquals(j, c);
		c.addLabour(1);
		assertEquals(0, j.nextIndex());
	}
}
