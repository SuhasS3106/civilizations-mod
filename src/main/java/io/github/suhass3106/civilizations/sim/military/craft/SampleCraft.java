package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.Locale;

public enum SampleCraft {
	TANK(6, 3.2, 2.4, 2.4),
	AIRCRAFT(8, 3, 2.4, 1),
	SHIP(28, 7, 3, 2);

	public static final int SHORTEST_SHIP = 14;
	public static final int LONGEST_SHIP = 64;
	private static final double PART_LENGTH = 8;

	private final int length;
	private final double width;
	private final double height;
	private final double seatHeight;

	SampleCraft(int length, double width, double height, double seatHeight) {
		this.length = length;
		this.width = width;
		this.height = height;
		this.seatHeight = seatHeight;
	}

	public int length() {
		return length;
	}

	public double width() {
		return width;
	}

	public double height() {
		return height;
	}

	public double seatHeight() {
		return seatHeight;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public MovementProfile profile(int craftLength) {
		return switch (this) {
			case TANK -> new MovementProfile("track", 0, 0.4, 0.02, 3, 1, 0);
			case AIRCRAFT -> new MovementProfile("wing", 0.9, 1.8, 0.008, 2.5, 0.5, 0);
			case SHIP -> new MovementProfile("hull", 0, 0.6, 0.01, 1, 0, waterDepth(craftLength));
		};
	}

	public Movement movement(int craftLength) {
		return switch (this) {
			case TANK -> new TrackMovement();
			case AIRCRAFT -> new WingMovement();
			case SHIP -> new HullMovement(craftLength / 2.0);
		};
	}

	public int partCount(int craftLength) {
		return this == SHIP ? (int) Math.round(craftLength / PART_LENGTH) + 1 : 0;
	}

	public double partOffset(int craftLength, int index) {
		double span = craftLength - width;
		return -span / 2 + span * index / (partCount(craftLength) - 1);
	}

	private static int waterDepth(int craftLength) {
		if (craftLength <= 14) {
			return 2;
		}
		if (craftLength <= 28) {
			return 3;
		}
		return craftLength <= 40 ? 4 : 5;
	}
}
