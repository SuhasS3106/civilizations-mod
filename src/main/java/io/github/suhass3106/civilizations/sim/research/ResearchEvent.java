package io.github.suhass3106.civilizations.sim.research;

public record ResearchEvent(int kingdomId, Kind kind, String topicId) {
	public enum Kind {
		STARTED, FINISHED, WAITING, NEW_ERA
	}
}
