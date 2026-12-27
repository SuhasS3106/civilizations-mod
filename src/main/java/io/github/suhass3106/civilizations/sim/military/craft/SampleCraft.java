package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.Locale;

public enum SampleCraft {
	TANK(6, CraftKind.TRACK, 3.2, 2.4, 2.4, 0.4, 3),
	AIRCRAFT(8, CraftKind.WING, 3, 2.4, 1, 1.8, 2.5),
	SHIP(28, CraftKind.HULL, 7, 3, 2, 0.6, 1);

	public static final int SHORTEST_SHIP = 14;
	public static final int LONGEST_SHIP = 64;

	private final int length;
	private final CraftKind kind;
	private final double width;
	private final double height;
	private final double seatHeight;
	private final double speed;
	private final double turnDegrees;

	SampleCraft(int length, CraftKind kind, double width, double height, double seatHeight, double speed,
			double turnDegrees) {
		this.length = length;
		this.kind = kind;
		this.width = width;
		this.height = height;
		this.seatHeight = seatHeight;
		this.speed = speed;
		this.turnDegrees = turnDegrees;
	}

	public int length() {
		return length;
	}

	public double seatHeight() {
		return seatHeight;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public CraftShape shape() {
		return shape(length);
	}

	public CraftShape shape(int craftLength) {
		return new CraftShape(id(), kind, craftLength, width, height, seatHeight, speed, turnDegrees,
			kind == CraftKind.HULL ? waterDepth(craftLength) : 0, CraftShape.Take.PROPELLER,
			CraftShape.inTheMiddle(seatHeight), CraftShape.Handling.PROPELLER, Weight.LIGHT);
	}

	public MovementProfile profile(int craftLength) {
		return shape(craftLength).profile();
	}

	public int partCount(int craftLength) {
		return shape(craftLength).partCount();
	}

	public double partOffset(int craftLength, int index) {
		return shape(craftLength).partOffset(index);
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
