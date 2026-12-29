package io.github.suhass3106.civilizations.sim.military.craft;

public record PartHealth(float body, float engine, float weapon) {
	public boolean isKnown() {
		return body >= 0;
	}

	public PartHealth destroyed() {
		return new PartHealth(0, Math.min(engine, 0), Math.min(weapon, 0));
	}
}
