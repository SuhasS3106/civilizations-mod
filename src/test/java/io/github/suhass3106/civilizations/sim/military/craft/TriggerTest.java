package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TriggerTest {
	@Test
	void fighterHasItsGunAndItsMissilesOnTwoButtons() {
		assertTrue(Trigger.HOLD.firesTheGun(CraftKind.WING, true, true));
		assertFalse(Trigger.CLICK.firesHeavyWeapons(CraftKind.WING, true));
		assertTrue(Trigger.SECOND.firesHeavyWeapons(CraftKind.WING, true));
	}

	@Test
	void bomberDropsBombsWithBothButtons() {
		assertFalse(Trigger.HOLD.firesTheGun(CraftKind.WING, false, true));
		assertTrue(Trigger.CLICK.firesHeavyWeapons(CraftKind.WING, false));
		assertTrue(Trigger.SECOND.firesHeavyWeapons(CraftKind.WING, false));
	}

	@Test
	void shipWithALightGunKeepsItsHeavyWeaponsOnAClick() {
		assertFalse(Trigger.HOLD.firesTheGun(CraftKind.HULL, true, true));
		assertTrue(Trigger.CLICK.firesHeavyWeapons(CraftKind.HULL, true));
		assertFalse(Trigger.SECOND.firesHeavyWeapons(CraftKind.HULL, true));
	}

	@Test
	void tankFiresItsMachineGunWithTheSecondButton() {
		assertTrue(Trigger.SECOND.firesTheGun(CraftKind.TRACK, true, true));
		assertFalse(Trigger.HOLD.firesTheGun(CraftKind.TRACK, true, true));
		assertTrue(Trigger.CLICK.firesHeavyWeapons(CraftKind.TRACK, true));
		assertFalse(Trigger.SECOND.firesHeavyWeapons(CraftKind.TRACK, true));
	}

	@Test
	void vehicleWithOnlyAMachineGunFiresItWithBothButtons() {
		assertTrue(Trigger.HOLD.firesTheGun(CraftKind.TRACK, true, false));
		assertTrue(Trigger.SECOND.firesTheGun(CraftKind.TRACK, true, false));
	}
}
