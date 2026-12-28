package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public record CraftShape(String model, CraftKind kind, int length, double width, double height, double seatHeight,
		double speed, double turnDegrees, int waterDepth, Take take, UnitType.Helm helm, Handling handling,
		Weight weight, Optional<FlightDeck> deck) {
	public CraftShape {
		deck = deck == null ? Optional.empty() : deck;
	}

	public CraftShape(String model, CraftKind kind, int length, double width, double height, double seatHeight,
			double speed, double turnDegrees, int waterDepth, Take take, UnitType.Helm helm, Handling handling,
			Weight weight) {
		this(model, kind, length, width, height, seatHeight, speed, turnDegrees, waterDepth, take, helm, handling,
			weight, Optional.empty());
	}
	private static final double PART_LENGTH = 8;
	private static final double PART_WIDTH = 7;
	private static final double PART_HEIGHT = 3;
	private static final double DECK_PART = 12.5;
	private static final double BELOW_THE_DECK = 0.1;
	private static final double STANDARD_TURN = 3;

	public record Handling(double boostSpeed, double agility) {
		public static final Handling PROPELLER = new Handling(0, 1);

		boolean isAJet() {
			return boostSpeed > 0;
		}
	}

	public record Take(double slowest, double acceleration) {
		public static final Take PROPELLER = new Take(0.9, 0.008);

		public static Take of(UnitType.Travel travel) {
			return new Take(travel.minimumSpeed() > 0 ? travel.minimumSpeed() : PROPELLER.slowest,
				travel.acceleration() > 0 ? travel.acceleration() : PROPELLER.acceleration);
		}
	}

	public static CraftShape of(UnitType type) {
		UnitType.Travel travel = type.movement();
		double turn = travel.turnRadius() <= 0 ? STANDARD_TURN
			: Math.min(STANDARD_TURN, Math.toDegrees(travel.speed() / travel.turnRadius()));
		return new CraftShape(type.body().model(), CraftKind.of(travel.kind()), (int) Math.ceil(type.body().length()),
			type.body().width(), type.body().height(), type.body().seatHeight(), travel.speed(), turn,
			(int) Math.ceil(travel.waterDepth()), Take.of(travel),
			type.body().helm().orElse(inTheMiddle(type.body().seatHeight())),
			new Handling(travel.boostSpeed(), travel.agility()), travel.weight(), type.body().deck());
	}

	public static UnitType.Helm inTheMiddle(double seatHeight) {
		return new UnitType.Helm(0, 0, seatHeight);
	}

	public Vec3d seat(Vec3d body, double yaw) {
		return new DeckSpot(helm.ahead(), helm.right()).world(body, yaw, helm.height());
	}

	public MovementProfile profile() {
		return switch (kind) {
			case TRACK -> MovementProfile.onLand("track", speed, turnDegrees, weight);
			case RAIL -> MovementProfile.onLand("rail", speed, turnDegrees, weight);
			case WING -> new MovementProfile("wing", take.slowest(), speed, take.acceleration(), turnDegrees, 0.5, 0);
			case HOVER -> new MovementProfile("hover", 0, speed, 0.02, turnDegrees, 0, 0);
			case TETHER -> new MovementProfile("tether", 0, speed, 0.02, turnDegrees, 0, 0);
			case HULL -> new MovementProfile("hull", 0, speed, 0.01, turnDegrees, 0, waterDepth);
		};
	}

	public Movement movement() {
		return switch (kind) {
			case TRACK -> new TrackMovement(weight.ticksToFullTurn(), length, width);
			case RAIL -> new RailMovement(length);
			case WING -> new WingMovement();
			case HOVER -> new HoverMovement();
			case TETHER -> new TetherMovement();
			case HULL -> new HullMovement(length / 2.0);
		};
	}

	public int partCount() {
		if (deck.isPresent()) {
			return deckRows() * deckColumns();
		}
		return kind == CraftKind.HULL ? (int) Math.round(length / PART_LENGTH) + 1 : 0;
	}

	public double partWidth() {
		return deck.isPresent() ? DECK_PART : PART_WIDTH;
	}

	public double partHeight() {
		return deck.map(flat -> flat.height() - BELOW_THE_DECK).orElse(PART_HEIGHT);
	}

	public double boxWidth() {
		return deck.isPresent() ? DECK_PART : width;
	}

	public double boxHeight() {
		return deck.isPresent() ? partHeight() : height;
	}

	public DeckSpot partSpot(int index) {
		if (deck.isEmpty()) {
			return new DeckSpot(partOffset(index), 0);
		}
		return new DeckSpot(middleOfCell(index / deckColumns(), deckRows(), length),
			middleOfCell(index % deckColumns(), deckColumns(), width));
	}

	private int deckRows() {
		return (int) Math.round(length / DECK_PART);
	}

	private int deckColumns() {
		return (int) Math.round(width / DECK_PART);
	}

	private static double middleOfCell(int cell, int cells, double size) {
		return size * ((cell + 0.5) / cells - 0.5);
	}

	public double partOffset(int index) {
		double span = length - width;
		return -span / 2 + span * index / (partCount() - 1);
	}
}
