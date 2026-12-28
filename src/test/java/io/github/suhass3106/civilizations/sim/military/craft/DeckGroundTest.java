package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DeckGroundTest {
	private static final double SEA = 62.0;
	private static final MotionGround FLAT_SEA = new MotionGround() {
		@Override
		public double height(double x, double z) {
			return SEA;
		}

		@Override
		public double waterDepth(double x, double z) {
			return 10;
		}

		@Override
		public boolean ready(int chunkX, int chunkZ) {
			return true;
		}
	};

	private static CraftShape carrierShape() {
		FlightDeck deck = new FlightDeck(5.5, 12.0, 24.0, 24.0, List.of(new DeckSpot(6, -2), new DeckSpot(-6, -2)));
		return new CraftShape("civilizations:aircraft_carrier", CraftKind.HULL, 64, 12, 11, 2, 0.55, 1, 6,
			CraftShape.Take.PROPELLER, CraftShape.inTheMiddle(2), CraftShape.Handling.PROPELLER, Weight.HEAVY,
			Optional.of(deck));
	}

	@Test
	void theDeckIsHigherThanTheSea() {
		DeckGround.Deck deck = new DeckGround.Deck(1, carrierShape(), CraftMotion.at(new Vec3d(0, SEA, 0), 0));
		DeckGround ground = new DeckGround(FLAT_SEA, List.of(deck), SEA + 6.0);
		assertEquals(SEA + 5.5, ground.height(0, 0), 1.0E-6);
		assertEquals(0.0, ground.waterDepth(0, 0), 1.0E-6);
		assertTrue(ground.deckAt(new Vec3d(0, SEA + 5.5, 0)).isPresent());
	}

	@Test
	void besideTheDeckIsTheSea() {
		DeckGround.Deck deck = new DeckGround.Deck(1, carrierShape(), CraftMotion.at(new Vec3d(0, SEA, 0), 0));
		DeckGround ground = new DeckGround(FLAT_SEA, List.of(deck), SEA + 6.0);
		assertEquals(SEA, ground.height(6.5, 0), 1.0E-6);
		assertEquals(10.0, ground.waterDepth(6.5, 0), 1.0E-6);
		assertTrue(ground.deckAt(new Vec3d(6.5, SEA + 5.5, 0)).isEmpty());
	}

	@Test
	void theDeckTurnsWithTheShip() {
		DeckGround.Deck deck = new DeckGround.Deck(1, carrierShape(), CraftMotion.at(new Vec3d(0, SEA, 0), 45));
		DeckGround ground = new DeckGround(FLAT_SEA, List.of(deck), SEA + 6.0);
		Vec3d bow = new DeckSpot(28, 0).world(new Vec3d(0, SEA, 0), 45, 5.5);
		assertEquals(SEA + 5.5, ground.height(bow.x(), bow.z()), 1.0E-6);
		assertEquals(SEA, ground.height(0, 28), 1.0E-6);
	}

	@Test
	void aPlaneBelowTheDeckDoesNotJumpUp() {
		DeckGround.Deck deck = new DeckGround.Deck(1, carrierShape(), CraftMotion.at(new Vec3d(0, SEA, 0), 0));
		DeckGround lowGround = new DeckGround(FLAT_SEA, List.of(deck), SEA + 4.0);
		assertEquals(SEA, lowGround.height(0, 0), 1.0E-6);
		assertTrue(lowGround.deckAt(new Vec3d(0, SEA + 4.0, 0)).isEmpty());
		DeckGround nearGround = new DeckGround(FLAT_SEA, List.of(deck), SEA + 4.6);
		assertEquals(SEA + 5.5, nearGround.height(0, 0), 1.0E-6);
		assertTrue(nearGround.deckAt(new Vec3d(0, SEA + 4.6, 0)).isPresent());
	}
}
