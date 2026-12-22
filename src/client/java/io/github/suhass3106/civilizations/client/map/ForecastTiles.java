package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ForecastTiles {
	static final int KEEP_DISTANCE = 27;

	private final Map<TileKey, ForecastTile> tiles = new HashMap<>();

	public void accept(List<ForecastTile> received) {
		if (received.isEmpty()) {
			return;
		}
		TileKey nearest = received.getFirst().key();
		tiles.keySet().removeIf(key -> key.distance(nearest) > KEEP_DISTANCE);
		received.forEach(tile -> tiles.put(tile.key(), tile));
	}

	public Optional<ForecastTile> at(TileKey key) {
		return Optional.ofNullable(tiles.get(key));
	}

	public void clear() {
		tiles.clear();
	}
}
