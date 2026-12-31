package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import java.util.Map;

public record LandTile(TileKey key, Map<Long, String> seatByChunk, Map<String, String> seatByLand,
		Map<Long, Integer> commonChunks, Map<Long, Integer> contestedLands) {
}
