package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class HighPartsTest {
	private static final double HALF = 0.3;
	private static final double TALL = 1.8;
	private static final double DECK = 1.5;
	private static final double LOW_ROOF = 2.625;
	private static final CraftShape CRUISER = ship("cruiser");
	private static final DeckSpot IN_THE_BRIDGE = new DeckSpot(8, 0);

	private static CraftShape ship(String unit) {
		return CraftShape.of(TestCatalogs.real().unit("civilizations:" + unit).orElseThrow());
	}

	private static List<CraftShape> ships() {
		return TestCatalogs.real().units().stream().filter(unit -> unit.movement().kind().equals("hull"))
			.map(CraftShape::of).toList();
	}

	private static CraftMotion at(double x, double z, double yaw) {
		return CraftMotion.at(new Vec3d(x, 0, z), yaw);
	}

	@Test
	void eachShipHasHighParts() {
		assertFalse(ships().isEmpty());
		for (CraftShape ship : ships()) {
			assertFalse(HighParts.of(ship.model()).isEmpty(), ship.model());
		}
	}

	@Test
	void highPartsAreAboveTheDeckAndOnTheShip() {
		for (CraftShape ship : ships()) {
			for (HighParts.Part part : HighParts.of(ship.model())) {
				assertTrue(part.bottom() >= HullBoxes.top(ship) && part.top() > part.bottom(), ship.model() + " " + part);
				assertTrue(part.back() >= -ship.length() / 2.0 - 1 && part.front() <= ship.length() / 2.0 + 1,
					ship.model() + " " + part);
			}
		}
	}

	@Test
	void theFlightDeckIsTheSolidDeck() {
		for (CraftShape ship : ships()) {
			ship.deck().ifPresent(deck -> assertEquals(HullBoxes.top(ship), deck.height(), 1.0E-6, ship.model()));
		}
	}

	@Test
	void aBridgeIsSolidAboveTheDeck() {
		Vec3d head = IN_THE_BRIDGE.world(Vec3d.ZERO, 30, DECK + 1.6);
		assertTrue(HullBoxes.near(CRUISER, at(0, 0, 30), head, 1).stream().anyMatch(box ->
			box.low().y() <= head.y() && box.high().y() >= head.y()
				&& box.low().x() <= head.x() && box.high().x() >= head.x()
				&& box.low().z() <= head.z() && box.high().z() >= head.z()));
	}

	@Test
	void aPersonOnARoofMovesWithTheShip() {
		DeckSpot onTheRoof = new DeckSpot(-2, 2);
		CraftMotion before = at(0, 0, 0);
		CraftMotion after = at(4, 3, 40);
		double roof = 2.5;
		Vec3d feet = onTheRoof.world(before.position(), before.yaw(), roof);
		assertTrue(HullBoxes.standsOn(CRUISER, before, feet, HALF));
		Vec3d carried = HullBoxes.carried(CRUISER, before, after, feet);
		assertEquals(0, carried.subtract(onTheRoof.world(after.position(), after.yaw(), roof)).length(), 1.0E-6);
	}

	@Test
	void aPersonInTheBridgeGoesOut() {
		Vec3d feet = new DeckSpot(8, 2).world(Vec3d.ZERO, 0, DECK);
		Vec3d free = HullBoxes.pushedOut(CRUISER, at(0, 0, 0), feet, HALF, TALL).orElseThrow();
		DeckSpot spot = DeckSpot.at(free, Vec3d.ZERO, 0);
		assertTrue(Math.abs(spot.across()) >= 2.375 + HALF - 1.0E-6, spot.toString());
		assertEquals(DECK, free.y(), 1.0E-6);
	}

	@Test
	void aFreeSpotIsBesideTheBridge() {
		for (CraftShape ship : ships()) {
			DeckSpot spot = HullBoxes.freeSpot(ship, new DeckSpot(ship.helm().ahead(), ship.helm().right()));
			Vec3d feet = spot.world(Vec3d.ZERO, 0, HullBoxes.top(ship));
			assertTrue(HullBoxes.standsOn(ship, at(0, 0, 0), feet, 0), ship.model() + " " + spot);
			assertTrue(HullBoxes.pushedOut(ship, at(0, 0, 0), feet, HALF, TALL)
				.filter(free -> free.y() == feet.y()).isEmpty(), ship.model() + " " + spot);
		}
	}

	@Test
	void aWalkerStopsAtTheBridgeAndSlidesAlongIt() {
		DeckSpot beside = new DeckSpot(8, 2.8);
		assertEquals(beside, HullBoxes.walked(CRUISER, beside, new DeckSpot(8, 2.6)));
		assertEquals(new DeckSpot(8.2, 2.8), HullBoxes.walked(CRUISER, beside, new DeckSpot(8.2, 2.6)));
		assertEquals(new DeckSpot(8, 3), HullBoxes.walked(CRUISER, beside, new DeckSpot(8, 3)));
	}

	@Test
	void thereIsNoFloorInTheAirBesideTheRoof() {
		assertFalse(HullBoxes.standsOn(CRUISER, at(0, 0, 0), new Vec3d(4, LOW_ROOF, 8), HALF));
	}
}
