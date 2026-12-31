package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class TerritoryRegion {
	public record Area(int minChunkX, int minChunkZ, int size) {
		boolean touches(TileKey tile) {
			TileKey first = TileKey.of(minChunkX, minChunkZ);
			TileKey last = TileKey.of(minChunkX + size - 1, minChunkZ + size - 1);
			return tile.x() >= first.x() && tile.x() <= last.x() && tile.z() >= first.z() && tile.z() <= last.z();
		}
	}

	private final Area area;
	private final AtomicReferenceArray<Optional<District>> chunks;
	private final AtomicInteger filled = new AtomicInteger();

	public TerritoryRegion(Area area) {
		this.area = area;
		this.chunks = new AtomicReferenceArray<>(area.size() * area.size());
	}

	public Area area() {
		return area;
	}

	public int filled() {
		return filled.get();
	}

	public boolean complete() {
		return filled.get() == chunks.length();
	}

	public boolean isFilled(int column, int row) {
		return chunks.get(index(column, row)) != null;
	}

	public Optional<District> at(int column, int row) {
		Optional<District> found = chunks.get(index(column, row));
		return found == null ? Optional.empty() : found;
	}

	public void fillFrom(TerritoryRegion other) {
		int shiftX = area.minChunkX() - other.area.minChunkX();
		int shiftZ = area.minChunkZ() - other.area.minChunkZ();
		for (int row = Math.max(0, -shiftZ); row < Math.min(area.size(), other.area.size() - shiftZ); row++) {
			for (int column = Math.max(0, -shiftX); column < Math.min(area.size(), other.area.size() - shiftX); column++) {
				if (other.isFilled(column + shiftX, row + shiftZ)) {
					fill(column, row, other.at(column + shiftX, row + shiftZ));
				}
			}
		}
	}

	void fill(int column, int row, Optional<District> district) {
		if (chunks.compareAndSet(index(column, row), null, district)) {
			filled.incrementAndGet();
		}
	}

	private int index(int column, int row) {
		return row * area.size() + column;
	}
}
