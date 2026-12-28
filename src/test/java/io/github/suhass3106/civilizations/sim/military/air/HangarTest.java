package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class HangarTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final UnitType FIGHTER = CATALOG.unit("civilizations:fighter").orElseThrow();
	private static final UnitType HELI = CATALOG.unit("civilizations:helicopter").orElseThrow();

	@Test
	void sixPlanesHaveSixPlaces() {
		CivWorldState state = new CivWorldState();
		Craft ship = new Craft(1, "Carrier", "civilizations:aircraft_carrier", 1, CraftMotion.at(new Vec3d(0, 62, 0), 0));
		state.military.crafts.add(ship);
		Hangar hangar = Hangar.of(state, CATALOG, ship);
		for (int i = 0; i < 6; i++) {
			Craft plane = new Craft(10 + i, "F" + i, "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 67.5, 0), 0));
			state.military.crafts.add(plane);
			assertTrue(hangar.store(plane));
		}
		long onDeck = hangar.hosted().stream().filter(c -> !c.stowed && c.deckPlace != null).count();
		long below = hangar.hosted().stream().filter(c -> c.stowed && c.deckPlace == null).count();
		assertEquals(5, onDeck);
		assertEquals(1, below);
	}

	@Test
	void theSeventhPlaneIsRefused() {
		CivWorldState state = new CivWorldState();
		Craft ship = new Craft(1, "Carrier", "civilizations:aircraft_carrier", 1, CraftMotion.at(new Vec3d(0, 62, 0), 0));
		state.military.crafts.add(ship);
		Hangar hangar = Hangar.of(state, CATALOG, ship);
		for (int i = 0; i < 6; i++) {
			Craft plane = new Craft(10 + i, "F" + i, "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 67.5, 0), 0));
			state.military.crafts.add(plane);
			assertTrue(hangar.store(plane));
		}
		Craft seventh = new Craft(20, "F7", "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 67.5, 0), 0));
		state.military.crafts.add(seventh);
		assertFalse(hangar.hasRoom(FIGHTER));
		assertFalse(hangar.store(seventh));
	}

	@Test
	void helicoptersHaveTheirOwnNumber() {
		CivWorldState state = new CivWorldState();
		Craft ship = new Craft(1, "JetCarrier", "civilizations:jet_carrier", 1, CraftMotion.at(new Vec3d(0, 62, 0), 0));
		state.military.crafts.add(ship);
		Hangar hangar = Hangar.of(state, CATALOG, ship);
		for (int i = 0; i < 8; i++) {
			Craft plane = new Craft(10 + i, "F" + i, "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 68, 0), 0));
			state.military.crafts.add(plane);
			assertTrue(hangar.store(plane));
		}
		assertFalse(hangar.hasRoom(FIGHTER));
		assertTrue(hangar.hasRoom(HELI));
		for (int i = 0; i < 4; i++) {
			Craft heli = new Craft(30 + i, "H" + i, "civilizations:helicopter", 1, CraftMotion.at(new Vec3d(0, 68, 0), 0));
			state.military.crafts.add(heli);
			assertTrue(hangar.store(heli));
		}
		assertFalse(hangar.hasRoom(HELI));
	}

	@Test
	void aPlaneOnTheDeckMovesWithTheShip() {
		CivWorldState state = new CivWorldState();
		Craft ship = new Craft(1, "Carrier", "civilizations:aircraft_carrier", 1, CraftMotion.at(new Vec3d(0, 62, 0), 0));
		Craft plane = new Craft(10, "F", "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 67.5, 0), 0));
		state.military.crafts.add(ship);
		state.military.crafts.add(plane);
		Hangar hangar = Hangar.of(state, CATALOG, ship);
		hangar.store(plane);
		DeckSpot spot = plane.deckPlace;
		ship.motion = CraftMotion.at(new Vec3d(400, 62, 300), 90);
		hangar.sort();
		assertEquals(spot, plane.deckPlace);
		assertEquals(0, spot.distance(DeckSpot.at(plane.motion.position(), ship.motion.position(), 90)), 1e-6);
	}

	@Test
	void aPlaneThatAPlayerParksElsewhereStaysThere() {
		CivWorldState state = new CivWorldState();
		Craft ship = new Craft(1, "Carrier", "civilizations:aircraft_carrier", 1, CraftMotion.at(new Vec3d(0, 62, 0), 0));
		Craft plane = new Craft(10, "F", "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 67.5, 0), 0));
		state.military.crafts.add(ship);
		state.military.crafts.add(plane);
		Hangar hangar = Hangar.of(state, CATALOG, ship);
		hangar.store(plane);
		CraftMotion elsewhere = CraftMotion.at(new Vec3d(900, 70, 0), 0);
		plane.steered = true;
		plane.motion = elsewhere;
		hangar.sort();
		plane.steered = false;
		hangar.sort();
		assertEquals(elsewhere, plane.motion);
		assertFalse(plane.stowed);
	}

	@Test
	void anOldWorldIsSorted() {
		CivWorldState state = new CivWorldState();
		Craft ship = new Craft(1, "Carrier", "civilizations:aircraft_carrier", 1, CraftMotion.at(new Vec3d(0, 62, 0), 0));
		state.military.crafts.add(ship);
		for (int i = 0; i < 6; i++) {
			Craft plane = new Craft(10 + i, "F" + i, "civilizations:fighter", 1, CraftMotion.at(new Vec3d(0, 67.5, 0), 0));
			state.military.crafts.add(plane);
		}
		Hangar hangar = Hangar.of(state, CATALOG, ship);
		hangar.sort();
		assertEquals(6, hangar.hosted().size());
		long onDeck = hangar.hosted().stream().filter(c -> !c.stowed && c.deckPlace != null).count();
		long below = hangar.hosted().stream().filter(c -> c.stowed && c.deckPlace == null).count();
		assertEquals(5, onDeck);
		assertEquals(1, below);
		Optional<DeckSpot> brought = hangar.bringUp(15);
		assertTrue(brought.isPresent());
		Craft sixth = state.military.crafts.stream().filter(c -> c.id == 15).findFirst().orElseThrow();
		assertFalse(sixth.stowed);
		assertEquals(brought.get(), sixth.deckPlace);
	}
}
