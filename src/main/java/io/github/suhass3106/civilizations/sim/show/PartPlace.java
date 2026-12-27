package io.github.suhass3106.civilizations.sim.show;

public record PartPlace(double turnX, double turnY, double turnZ, double moveX, double moveY, double moveZ,
		boolean drawn) {
	public static final PartPlace REST = new PartPlace(0, 0, 0, 0, 0, 0, true);
	public static final PartPlace HIDDEN = new PartPlace(0, 0, 0, 0, 0, 0, false);

	public static PartPlace turnedX(double degrees) {
		return new PartPlace(degrees, 0, 0, 0, 0, 0, true);
	}

	public static PartPlace turnedY(double degrees) {
		return new PartPlace(0, degrees, 0, 0, 0, 0, true);
	}

	public static PartPlace turnedZ(double degrees) {
		return new PartPlace(0, 0, degrees, 0, 0, 0, true);
	}

	public static PartPlace moved(double x, double y, double z) {
		return new PartPlace(0, 0, 0, x, y, z, true);
	}
}
