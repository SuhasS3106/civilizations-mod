package io.github.suhass3106.civilizations.sim.military.type;

public record Worn(double armour, double toughness, double knockbackResistance, boolean shield) {
	public static final Worn NOTHING = new Worn(0, 0, 0, false);
}
