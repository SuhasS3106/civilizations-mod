package io.github.suhass3106.civilizations.sim.military.craft;

public record EngineTone(double volume, double pitch) {
	public static final EngineTone SILENT = new EngineTone(0, 1);
	public static final double LOWEST_PITCH = 0.5;
	public static final double HIGHEST_PITCH = 2;
	private static final double IDLE_VOLUME = 0.4;
	private static final double IDLE_PITCH = 0.8;
	private static final double PITCH_OF_SPEED = 0.45;
	private static final double ROTOR_VOLUME = 0.8;
	private static final double ROTOR_PITCH = 0.95;
	private static final double ROTOR_PITCH_OF_SPEED = 0.15;
	private static final double SLOW_TURN = 0.05;
	private static final double FAST_TURN = 3;
	private static final double BOMB_PITCH = 1.3;
	private static final double BOMB_PITCH_OF_FALL = 0.3;
	private static final double LOWEST_BOMB = 0.7;

	public static EngineTone engine(CraftKind kind, boolean runs, double speedShare) {
		if (!runs) {
			return SILENT;
		}
		double share = Math.clamp(speedShare, 0, 1);
		return kind == CraftKind.HOVER
			? new EngineTone(ROTOR_VOLUME + (1 - ROTOR_VOLUME) * share, ROTOR_PITCH + ROTOR_PITCH_OF_SPEED * share)
			: new EngineTone(IDLE_VOLUME + (1 - IDLE_VOLUME) * share, IDLE_PITCH + PITCH_OF_SPEED * share);
	}

	public static EngineTone booster(boolean works) {
		return works ? new EngineTone(1, 1) : SILENT;
	}

	public static EngineTone turret(double degreesInATick) {
		double turn = Math.abs(degreesInATick);
		return turn < SLOW_TURN ? SILENT : new EngineTone(0.5, 0.9 + 0.3 * Math.min(1, turn / FAST_TURN));
	}

	public static EngineTone fallingBomb(double fall) {
		return new EngineTone(1, Math.clamp(BOMB_PITCH - fall * BOMB_PITCH_OF_FALL, LOWEST_BOMB, BOMB_PITCH));
	}

	public EngineTone higher(double factor) {
		return new EngineTone(volume, Math.clamp(pitch * factor, LOWEST_PITCH, HIGHEST_PITCH));
	}

	public EngineTone towards(EngineTone next, double part) {
		double heard = next.volume == 0 ? pitch : next.pitch;
		return new EngineTone(volume + (next.volume - volume) * part, pitch + (heard - pitch) * part);
	}
}
