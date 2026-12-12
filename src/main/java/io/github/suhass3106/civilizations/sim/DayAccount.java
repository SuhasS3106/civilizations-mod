package io.github.suhass3106.civilizations.sim;

public record DayAccount(
	long day,
	long taxes,
	long levy,
	long wagesOwed,
	long upkeepOwed,
	long paid,
	long foodProduced,
	long foodEaten
) {
	public long net() {
		return taxes + levy - paid;
	}
}
