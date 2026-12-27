package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Approval;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RestoreTest {
	private static WorkItem item(int x) {
		return new WorkItem(WorkKind.PLACE, new Pos(x, 65, 0), "minecraft:stone", 1);
	}

	@Test
	void jobRestoresProgress() {
		Building target = new Building(7, Building.HOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 2, 0);
		ConstructionJob job = new ConstructionJob(1, ConstructionJob.Type.BUILD, target, Effects.NONE,
			List.of(item(0), item(1), item(2)), List.of(new CoinsCost(80)));
		job.addLabour(1.5);
		ConstructionJob restored = ConstructionJob.restore(job.id, job.type, job.target, job.effects, job.items(),
			job.labour(), job.nextIndex(), job.paid());
		assertEquals(job, restored);
	}

	@Test
	void stockpileRestoresWithoutCapacityCheck() {
		Stockpile restored = Stockpile.restore(5, Map.of("minecraft:stone", 9L));
		assertEquals(9L, restored.counts().get("minecraft:stone"));
		assertEquals(5, restored.capacity());
	}

	@Test
	void approvalRestoresEvents() {
		Approval a = new Approval();
		a.set(70);
		a.addEvent("feast", 10, SimConfig.defaults());
		assertEquals(a, Approval.restore(a.value(), a.factors(), a.events()));
	}
}
