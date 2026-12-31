package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public record LandTile(TileKey key, Map<Long, String> seatByChunk, Map<Long, ResourceLand> landByChunk,
		Map<String, String> seatByLand, Map<Long, Integer> commonChunks, Map<Long, Integer> contestedLands) {
	Stream<TileKey> homesOfLands() {
		return landByChunk.values().stream().map(TileKey::of);
	}

	public Optional<District> district(ChunkKey chunk) {
		ResourceLand land = landByChunk.get(chunk.packed());
		if (land != null) {
			return Optional.of(new District(land.key(), land.resource()));
		}
		return Optional.ofNullable(seatByChunk.get(chunk.packed())).map(seat -> new District(seat, null));
	}
}
