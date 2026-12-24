package io.github.suhass3106.civilizations.sim.military;

public final class Morale {
	public static final double SHAKEN_BELOW = 40;
	public static final double BROKEN_BELOW = 20;
	private static final double ALL_LOST = 130;
	private static final double DEAD_LEADER = 15;
	private static final double TWO_SIDES = 10;
	private static final double PLAYER_LEADER = 10;
	private static final double WIN = 10;
	private static final double HOLD_PART = 0.75;
	private static final double WORST_BALANCE = 1.5;

	public enum State {
		STEADY,
		SHAKEN,
		BROKEN
	}

	public record MoraleInput(double lostPart, boolean leaderDied, boolean enemiesOnTwoSides, boolean playerLeads,
			boolean won, boolean holds, double enemiesForEachFriend) {
		public static final MoraleInput NOTHING = new MoraleInput(0, false, false, false, false, false, 1);

		public static MoraleInput losses(double lostPart, boolean leaderDied, boolean holds,
				double enemiesForEachFriend) {
			return new MoraleInput(lostPart, leaderDied, false, false, false, holds, enemiesForEachFriend);
		}
	}

	private Morale() {
	}

	public static double change(MoraleInput input) {
		double fear = input.lostPart() * ALL_LOST * Math.clamp(input.enemiesForEachFriend(), 1, WORST_BALANCE)
			+ (input.leaderDied() ? DEAD_LEADER : 0)
			+ (input.enemiesOnTwoSides() ? TWO_SIDES : 0);
		double hope = (input.playerLeads() ? PLAYER_LEADER : 0) + (input.won() ? WIN : 0);
		return hope - fear * (input.holds() ? HOLD_PART : 1);
	}

	public static void apply(Squad squad, MoraleInput input) {
		squad.morale = Math.clamp(squad.morale + change(input), 0, Squad.FULL_MORALE);
	}

	public static State state(double morale) {
		if (morale < BROKEN_BELOW) {
			return State.BROKEN;
		}
		return morale < SHAKEN_BELOW ? State.SHAKEN : State.STEADY;
	}
}
