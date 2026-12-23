package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

final class TerrainStream {
	static final int MAX_TILES_PER_SYNC = 32;

	private final Set<TileKey> sent = new HashSet<>();
	private MapWindow window;
	private List<TileKey> wanted = List.of();

	List<ForecastTile> next(MapWindow current, Predicate<TileKey> seen,
			Function<TileKey, Optional<ForecastTile>> forecast) {
		if (!current.equals(window)) {
			window = current;
			wanted = current.tilesFromTheMiddle();
			sent.retainAll(new HashSet<>(wanted));
		}
		List<ForecastTile> ready = new ArrayList<>();
		for (TileKey key : wanted) {
			if (ready.size() == MAX_TILES_PER_SYNC) {
				break;
			}
			if (!sent.contains(key) && seen.test(key)) {
				forecast.apply(key).ifPresent(ready::add);
			}
		}
		ready.forEach(tile -> sent.add(tile.key()));
		return ready;
	}
}
