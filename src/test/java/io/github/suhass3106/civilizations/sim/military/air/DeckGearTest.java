package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeckGearTest {
	private static final FlightDeck DECK = new FlightDeck(5.5, 12.0, 24.0, 24.0,
		List.of(new DeckSpot(6, -2), new DeckSpot(-6, -2)));
	private static final double LOWEST_SPEED = 0.5;

	@Test
	void theCatapultGivesTheFlightSpeed() {
		CraftMotion ship = CraftMotion.at(new Vec3d(0, 62, 0), 0);
		CraftMotion plane = CraftMotion.at(new Vec3d(0, 67.5, 20), 0);
		CraftMotion launched = DeckGear.thrown(plane, ship, LOWEST_SPEED);
		assertEquals(0.6, launched.speed(), 1e-6);
	}

	@Test
	void theSpeedOfTheShipIsAdded() {
		CraftMotion ship = new CraftMotion(new Vec3d(0, 62, 0), 0, 0, 0, 0.3);
		CraftMotion plane = CraftMotion.at(new Vec3d(0, 67.5, 20), 0);
		CraftMotion launched = DeckGear.thrown(plane, ship, LOWEST_SPEED);
		assertEquals(0.9, launched.speed(), 1e-6);
	}

	@Test
	void theCableStopsAPlaneInSixteenBlocks() {
		CraftMotion ship = CraftMotion.at(new Vec3d(0, 62, 0), 0);
		Vec3d start = new Vec3d(0, 67.5, -20);
		CraftMotion plane = new CraftMotion(start, 0, 0, 0, LOWEST_SPEED * 1.5);
		assertTrue(DeckGear.caught(plane, ship, DECK, LOWEST_SPEED));
		int ticks = 0;
		while (plane.speed() > 0 && ticks < 200) {
			plane = DeckGear.stopped(plane, ship);
			ticks++;
		}
		assertEquals(0.0, plane.speed(), 1e-6);
		double travelled = plane.position().subtract(start).horizontalLength();
		assertTrue(travelled <= DeckGear.STOP_DISTANCE, "Expected <= 16 blocks, got " + travelled);
	}

	@Test
	void aFastPlaneIsNotCaught() {
		CraftMotion ship = CraftMotion.at(new Vec3d(0, 62, 0), 0);
		CraftMotion plane = new CraftMotion(new Vec3d(0, 67.5, -20), 0, 0, 0, LOWEST_SPEED * 1.8);
		assertFalse(DeckGear.caught(plane, ship, DECK, LOWEST_SPEED));
	}

	@Test
	void aPlaneOutsideTheRearIsNotCaught() {
		CraftMotion ship = CraftMotion.at(new Vec3d(0, 62, 0), 0);
		CraftMotion plane = new CraftMotion(new Vec3d(0, 67.5, 10), 0, 0, 0, LOWEST_SPEED * 1.2);
		assertFalse(DeckGear.caught(plane, ship, DECK, LOWEST_SPEED));
	}
}
