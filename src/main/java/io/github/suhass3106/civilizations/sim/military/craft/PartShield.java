package io.github.suhass3106.civilizations.sim.military.craft;

public record PartShield(double lastDamage, int ticks) {
	public static final PartShield NONE = new PartShield(0, 0);

	public PartShield after(int passed) {
		return new PartShield(lastDamage, Math.max(0, ticks - passed));
	}
}
