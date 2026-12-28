package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.List;

public record FlightDeck(double height, double width, double catapult, double cable, List<DeckSpot> places) {
	public FlightDeck {
		places = List.copyOf(places);
	}

	public boolean contains(DeckSpot spot, double length) {
		return Math.abs(spot.along()) <= length / 2.0 && Math.abs(spot.across()) <= width / 2.0;
	}

	public boolean onCatapult(DeckSpot spot, double length) {
		return contains(spot, length) && spot.along() >= length / 2.0 - catapult;
	}

	public boolean onCable(DeckSpot spot, double length) {
		return contains(spot, length) && spot.along() <= -length / 2.0 + cable;
	}
}
