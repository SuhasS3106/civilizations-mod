package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class TerritoryRegion {
	public record Area(int minChunkX, int minChunkZ, int size) {
	}

	private final Area area;
	private final AtomicReferenceArray<Optional<District>> chunks;
	private final AtomicInteger filled = new AtomicInteger();

	TerritoryRegion(Area area) {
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

	void fill(int column, int row, Optional<District> district) {
		if (chunks.compareAndSet(index(column, row), null, district)) {
			filled.incrementAndGet();
		}
	}

	private int index(int column, int row) {
		return row * area.size() + column;
	}
}
