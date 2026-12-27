package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeatWorkTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final UnitType BATTLE_TANK = CATALOG.unit("civilizations:battle_tank").orElseThrow();

	@Test
	void theGunnerHasTheMainGun() {
		assertEquals(List.of("civilizations:battle_tank_gun"), SeatWork.weapons(BATTLE_TANK, "gunner", true));
	}

	@Test
	void theDriverHasTheMachineGun() {
		assertEquals(List.of("civilizations:machine_gun"), SeatWork.weapons(BATTLE_TANK, "driver", true));
	}

	@Test
	void aDriverAloneHasAllWeapons() {
		assertEquals(List.of("civilizations:battle_tank_gun", "civilizations:machine_gun"),
			SeatWork.weapons(BATTLE_TANK, "driver", false));
	}

	@Test
	void aLoaderMakesTheReloadFaster() {
		assertEquals(60, SeatWork.reload(80, true, true));
		assertEquals(80, SeatWork.reload(80, true, false));
		assertEquals(80, SeatWork.reload(80, false, true));
	}

	@Test
	void sailorsSpottersAndGuardsLookFar() {
		assertTrue(SeatWork.looksFar("sailor"));
		assertTrue(SeatWork.looksFar("sailor_2"));
		assertTrue(SeatWork.looksFar("spotter"));
		assertTrue(SeatWork.looksFar("guard"));
		assertFalse(SeatWork.looksFar("driver"));
		assertFalse(SeatWork.looksFar("gunner"));
		assertFalse(SeatWork.looksFar("loader"));
	}
}
