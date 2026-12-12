package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;
import org.junit.jupiter.api.Test;

class JobStageTest {
	private static WorkItem item(WorkKind kind) {
		return new WorkItem(kind, new Pos(0, 65, 0), "minecraft:stone", 1);
	}

	@Test
	void clearFirst() {
		ConstructionJob job = ConstructionJobTest.job(ConstructionJob.Type.BUILD, List.of(item(WorkKind.CLEAR), item(WorkKind.PLACE)));
		assertEquals(JobStage.CLEARING, JobStage.of(job));
	}

	@Test
	void levelAfterClear() {
		ConstructionJob job = ConstructionJobTest.job(ConstructionJob.Type.BUILD, List.of(item(WorkKind.CLEAR), item(WorkKind.LEVEL)));
		job.addLabour(1);
		assertEquals(JobStage.LEVELLING, JobStage.of(job));
	}

	@Test
	void placeIsBuilding() {
		ConstructionJob job = ConstructionJobTest.job(ConstructionJob.Type.BUILD, List.of(item(WorkKind.PLACE)));
		assertEquals(JobStage.BUILDING, JobStage.of(job));
	}

	@Test
	void demolishIsDemolishing() {
		ConstructionJob job = ConstructionJobTest.job(ConstructionJob.Type.DEMOLISH, List.of(item(WorkKind.REMOVE)));
		assertEquals(JobStage.DEMOLISHING, JobStage.of(job));
	}

	@Test
	void finishedIsDone() {
		ConstructionJob job = ConstructionJobTest.job(ConstructionJob.Type.BUILD, List.of(item(WorkKind.PLACE)));
		job.addLabour(5);
		assertEquals(JobStage.DONE, JobStage.of(job));
	}
}
