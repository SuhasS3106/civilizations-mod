package io.github.suhass3106.civilizations.sim.research;

public record Missing(Kind kind, String what, long wanted, long have) {
	public enum Kind {
		ERA, TOPIC, KNOWLEDGE, LIBRARY, BUILDING, GOODS
	}
}
