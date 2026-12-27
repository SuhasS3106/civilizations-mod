package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import org.junit.jupiter.api.Test;

class BlockStrainTest {
	private static final Pos PLACE = new Pos(1, 64, 1);
	private static final String BRICKS = "minecraft:stone_bricks";
	private static final double WALL = 18;
	private static final double SHOT = 7;

	private final BlockStrain strain = new BlockStrain();

	@Test
	void aWeakBlockBreaksAtOnce() {
		assertTrue(strain.hit(PLACE, "minecraft:oak_planks", 3, 8.75, 0));
		assertEquals(0, strain.size());
	}

	@Test
	void aWallNeedsMoreHits() {
		assertFalse(strain.hit(PLACE, BRICKS, WALL, SHOT, 0));
		assertFalse(strain.hit(PLACE, BRICKS, WALL, SHOT, 1));
		assertTrue(strain.hit(PLACE, BRICKS, WALL, SHOT, 2));
	}

	@Test
	void damageIsForgottenAfterFiveMinutes() {
		strain.hit(PLACE, BRICKS, WALL, SHOT, 0);
		strain.forget(BlockStrain.FORGETS_AFTER);
		assertEquals(1, strain.size());
		strain.forget(BlockStrain.FORGETS_AFTER + 1);
		assertEquals(0, strain.size());
		assertFalse(strain.hit(PLACE, BRICKS, WALL, SHOT, 6001));
		assertFalse(strain.hit(PLACE, BRICKS, WALL, SHOT, 6002));
	}

	@Test
	void aNewBlockStartsWithoutDamage() {
		strain.hit(PLACE, BRICKS, WALL, SHOT, 0);
		strain.hit(PLACE, BRICKS, WALL, SHOT, 1);
		assertFalse(strain.hit(PLACE, "minecraft:oak_log", WALL, SHOT, 2));
	}

	@Test
	void aMinedBlockLeavesNoDamage() {
		strain.hit(PLACE, BRICKS, WALL, SHOT, 0);
		strain.hit(PLACE, BRICKS, WALL, SHOT, 1);
		strain.clear(PLACE);
		assertFalse(strain.hit(PLACE, BRICKS, WALL, SHOT, 2));
	}

	@Test
	void bedrockIsNotRemembered() {
		assertFalse(strain.hit(PLACE, "minecraft:bedrock", 3_600_000, SHOT, 0));
		assertEquals(0, strain.size());
	}

	@Test
	void forceDecreasesWithDistance() {
		assertEquals(17.5, BlockStrain.force(2.5, 2, 0));
		assertEquals(8.75, BlockStrain.force(2.5, 2, 2));
		assertTrue(BlockStrain.force(2.5, 2, 1) < BlockStrain.force(2.5, 2, 0));
		assertEquals(0, BlockStrain.force(2.5, 2, 2.1));
	}
}
