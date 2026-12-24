package io.github.suhass3106.civilizations.sim.world;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RememberedLand implements RiverDrainage.LandGrid {
	private static final int SIDE_BITS = 6;
	private static final int SIDE = 1 << SIDE_BITS;
	private static final int MASK = SIDE - 1;
	private static final int MAX_REGIONS = 4096;
	private static final Land[] LANDS = Land.values();

	private record Region(int x, int z) {
	}

	private final RiverDrainage.LandGrid source;
	private final Map<Region, byte[]> regions = new LinkedHashMap<>(16, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Region, byte[]> eldest) {
			return size() > MAX_REGIONS;
		}
	};

	public RememberedLand(RiverDrainage.LandGrid source) {
		this.source = source;
	}

	@Override
	public Land at(int cellX, int cellZ) {
		byte[] region = regions.computeIfAbsent(new Region(cellX >> SIDE_BITS, cellZ >> SIDE_BITS),
			key -> new byte[SIDE * SIDE]);
		int index = (cellZ & MASK) * SIDE + (cellX & MASK);
		if (region[index] == 0) {
			region[index] = (byte) (source.at(cellX, cellZ).ordinal() + 1);
		}
		return LANDS[region[index] - 1];
	}
}
