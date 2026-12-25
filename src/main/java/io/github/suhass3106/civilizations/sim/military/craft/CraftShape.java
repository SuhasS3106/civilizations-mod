package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.type.UnitType;

public record CraftShape(String model, CraftKind kind, int length, double width, double height, double seatHeight,
		double speed, double turnDegrees, int waterDepth) {
	private static final double PART_LENGTH = 8;
	private static final double STANDARD_TURN = 3;
	private static final double SLOWEST_AIRCRAFT = 0.9;

	public static CraftShape of(UnitType type) {
		UnitType.Travel travel = type.movement();
		double turn = travel.turnRadius() <= 0 ? STANDARD_TURN
			: Math.min(STANDARD_TURN, Math.toDegrees(travel.speed() / travel.turnRadius()));
		return new CraftShape(type.body().model(), CraftKind.of(travel.kind()), (int) Math.ceil(type.body().length()),
			type.body().width(), type.body().height(), type.body().seatHeight(), travel.speed(), turn,
			(int) Math.ceil(travel.waterDepth()));
	}

	public MovementProfile profile() {
		return switch (kind) {
			case TRACK -> new MovementProfile("track", 0, speed, 0.02, turnDegrees, 1, 0);
			case WING -> new MovementProfile("wing", SLOWEST_AIRCRAFT, speed, 0.008, turnDegrees, 0.5, 0);
			case HULL -> new MovementProfile("hull", 0, speed, 0.01, turnDegrees, 0, waterDepth);
		};
	}

	public Movement movement() {
		return switch (kind) {
			case TRACK -> new TrackMovement();
			case WING -> new WingMovement();
			case HULL -> new HullMovement(length / 2.0);
		};
	}

	public int partCount() {
		return kind == CraftKind.HULL ? (int) Math.round(length / PART_LENGTH) + 1 : 0;
	}

	public double partOffset(int index) {
		double span = length - width;
		return -span / 2 + span * index / (partCount() - 1);
	}
}
