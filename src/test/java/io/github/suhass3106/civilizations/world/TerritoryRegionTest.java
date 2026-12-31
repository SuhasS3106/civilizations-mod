package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TerritoryRegionTest {
	private static final int SIZE = 6;

	private static TerritoryRegion full(int minChunkX, int minChunkZ) {
		TerritoryRegion region = new TerritoryRegion(new Area(minChunkX, minChunkZ, SIZE));
		for (int row = 0; row < SIZE; row++) {
			for (int column = 0; column < SIZE; column++) {
				region.fill(column, row, district(minChunkX + column, minChunkZ + row));
			}
		}
		return region;
	}

	private static Optional<District> district(int chunkX, int chunkZ) {
		return Optional.of(new District(chunkX + ":" + chunkZ, null));
	}

	@Test
	void aMovedRegionKeepsTheChunksThatItSharesWithTheLast() {
		for (int moveX = -2; moveX <= 2; moveX++) {
			for (int moveZ = -2; moveZ <= 2; moveZ++) {
				TerritoryRegion moved = new TerritoryRegion(new Area(10 + moveX, -3 + moveZ, SIZE));
				moved.fillFrom(full(10, -3));
				assertEquals((SIZE - Math.abs(moveX)) * (SIZE - Math.abs(moveZ)), moved.filled());
				int column = Math.max(0, -moveX);
				int row = Math.max(0, -moveZ);
				assertEquals(district(10 + moveX + column, -3 + moveZ + row), moved.at(column, row));
			}
		}
	}

	@Test
	void aRegionFarAwayGetsNothing() {
		TerritoryRegion far = new TerritoryRegion(new Area(100, 100, SIZE));
		far.fillFrom(full(0, 0));
		assertEquals(0, far.filled());
		assertFalse(far.isFilled(0, 0));
	}

	@Test
	void aNewRegionReplacesTheOldOneWhenItIsComplete() {
		Area area = new Area(0, 0, SIZE);
		TerritoryRegion old = full(0, 0);
		TerritoryRegion started = new TerritoryRegion(area);
		ShownRegion shown = new ShownRegion();
		assertSame(old, shown.update(area, ignored -> old));
		assertSame(old, shown.update(area, ignored -> started));
		assertEquals(0, started.filled());
		TerritoryRegion complete = full(0, 0);
		assertSame(complete, shown.update(area, ignored -> complete));
	}

	@Test
	void aMovedMapDoesNotCopyOldLand() {
		TerritoryRegion old = full(0, 0);
		TerritoryRegion changed = new TerritoryRegion(old.area());
		TerritoryRegion moved = new TerritoryRegion(new Area(1, 0, SIZE));
		ShownRegion shown = new ShownRegion();
		shown.update(old.area(), ignored -> old);
		assertSame(old, shown.update(moved.area(), area -> area.equals(old.area()) ? changed : moved));
		assertEquals(0, moved.filled());
	}

	@Test
	void aTileTouchesTheAreaThatHasItsChunks() {
		Area area = new Area(30, -40, 64);
		assertTrue(area.touches(new TileKey(0, -2)));
		assertTrue(area.touches(new TileKey(2, 0)));
		assertFalse(area.touches(new TileKey(3, 0)));
		assertFalse(area.touches(new TileKey(0, 1)));
	}

	@Test
	void anUnknownChunkStaysUnknown() {
		TerritoryRegion partial = new TerritoryRegion(new Area(0, 0, SIZE));
		partial.fill(2, 2, Optional.empty());
		TerritoryRegion moved = new TerritoryRegion(new Area(1, 1, SIZE));
		moved.fillFrom(partial);
		assertEquals(1, moved.filled());
	}
}
