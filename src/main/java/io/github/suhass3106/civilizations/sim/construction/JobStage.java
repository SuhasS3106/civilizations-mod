package io.github.suhass3106.civilizations.sim.construction;

public enum JobStage {
	CLEARING,
	LEVELLING,
	BUILDING,
	DEMOLISHING,
	DONE;

	public static JobStage of(ConstructionJob job) {
		if (job.type == ConstructionJob.Type.DEMOLISH) {
			return DEMOLISHING;
		}
		if (job.done()) {
			return DONE;
		}
		return switch (job.items().get(job.nextIndex()).kind()) {
			case CLEAR -> CLEARING;
			case LEVEL -> LEVELLING;
			default -> BUILDING;
		};
	}
}
