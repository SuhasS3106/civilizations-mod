package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MapTerrainTest {
	@Test
	void voidPacksToZero() {
		assertEquals((byte) 0, MapTerrain.pack(MapTerrain.Kind.VOID, 0, 0));
	}

	@Test
	void roundTripsAllKindsShadesAndVariants() {
		for (MapTerrain.Kind kind : MapTerrain.Kind.values()) {
			for (int shade = 0; shade < 4; shade++) {
				for (int variant = 0; variant < 4; variant++) {
					byte packed = MapTerrain.pack(kind, shade, variant);
					assertEquals(kind, MapTerrain.kind(packed));
					assertEquals(shade, MapTerrain.shade(packed));
					assertEquals(variant, MapTerrain.variant(packed));
				}
			}
		}
	}
}
