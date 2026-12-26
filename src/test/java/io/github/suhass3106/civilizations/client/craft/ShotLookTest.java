package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.military.craft.StoneProjectile;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ShotLookTest {
	private static final Path WEAPONS = Path.of("src/main/resources/data/civilizations/civ_weapon");
	private static final double SMALL = 0.01;

	@Test
	void eachShotIsFromAWeaponThatExists() {
		ShotLook.ALL.stream().flatMap(look -> look.loads().stream()).filter(load -> !load.equals(StoneProjectile.PARCEL))
			.forEach(load -> assertTrue(Files.exists(WEAPONS.resolve(load.split(":")[1] + ".json")), load));
	}

	@Test
	void oldGunsKeepTheirBallsAndStones() {
		assertTrue(ShotLook.of("civilizations:cannon").isEmpty());
		assertTrue(ShotLook.of("civilizations:catapult").isEmpty());
		assertTrue(ShotLook.of("").isEmpty());
	}

	@Test
	void shotPointsWhereItFlies() {
		assertEquals(0, ShotRenderer.yaw(new Vec3(0, 0, 1)), SMALL);
		assertEquals(-90, ShotRenderer.yaw(new Vec3(1, 0, 0)), SMALL);
		assertEquals(90, ShotRenderer.pitch(new Vec3(0, -1, 0)), SMALL);
		assertEquals(-45, ShotRenderer.pitch(new Vec3(0, 1, 1)), SMALL);
	}
}
