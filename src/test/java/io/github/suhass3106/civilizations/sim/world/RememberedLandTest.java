package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RememberedLandTest {
	@Test
	void asksTheSourceOncePerCell() {
		int[] asked = {0};
		RememberedLand lands = new RememberedLand((x, z) -> {
			asked[0]++;
			return Land.RIVER;
		});
		lands.at(-70, 5);
		assertEquals(Land.RIVER, lands.at(-70, 5));
		assertEquals(1, asked[0]);
	}

	@Test
	void keepsCellsApart() {
		RiverDrainage.LandGrid source = (x, z) -> Land.values()[Math.floorMod(x * 3 + z, Land.values().length)];
		RememberedLand lands = new RememberedLand(source);
		for (int pass = 0; pass < 2; pass++) {
			for (int x = -100; x < 100; x++) {
				for (int z = -100; z < 100; z++) {
					assertEquals(source.at(x, z), lands.at(x, z));
				}
			}
		}
	}
}
