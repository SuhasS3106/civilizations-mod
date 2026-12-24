package io.github.suhass3106.civilizations.sim.military;

public record CombatValues(double maxHealth, double attackDamage, int attackInterval, double reach, String weaponId,
		double armour, double toughness, double knockbackResistance, double protection, double extraDamage,
		boolean shield) {
	public static final CombatValues UNARMED = new CombatValues(20, 1, 20, 2, "", 0, 0, 0, 0, 0, false);
	private static final double LONGEST_CLOSE_REACH = 6;

	public boolean shoots() {
		return reach > LONGEST_CLOSE_REACH;
	}
}
