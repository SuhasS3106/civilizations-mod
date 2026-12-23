package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class TerrainStreamTest {
	private static final MapWindow HOME = MapWindow.around(0, 0);

	private static Optional<ForecastTile> ready(TileKey key) {
		return Optional.of(new ForecastTile(key, new byte[ForecastTile.CELLS * ForecastTile.CELLS]));
	}

	private static Set<TileKey> drain(TerrainStream stream, MapWindow window) {
		return drain(stream, window, key -> true);
	}

	private static Set<TileKey> drain(TerrainStream stream, MapWindow window, Predicate<TileKey> seen) {
		Set<TileKey> sent = new HashSet<>();
		List<ForecastTile> next = stream.next(window, seen, TerrainStreamTest::ready);
		while (!next.isEmpty()) {
			assertTrue(next.size() <= TerrainStream.MAX_TILES_PER_SYNC);
			next.forEach(tile -> assertTrue(sent.add(tile.key())));
			next = stream.next(window, seen, TerrainStreamTest::ready);
		}
		return sent;
	}

	@Test
	void eachTileOfTheWindowGoesOnce() {
		assertEquals(new HashSet<>(HOME.tilesFromTheMiddle()), drain(new TerrainStream(), HOME));
	}

	@Test
	void aTileThatIsNotReadyGoesLater() {
		TerrainStream stream = new TerrainStream();
		assertTrue(stream.next(HOME, key -> true, key -> Optional.empty()).isEmpty());
		assertEquals(TerrainStream.MAX_TILES_PER_SYNC,
			stream.next(HOME, key -> true, TerrainStreamTest::ready).size());
	}

	@Test
	void anUnseenTileGoesOnlyAfterThePlayerSeesIt() {
		TerrainStream stream = new TerrainStream();
		TileKey first = new TileKey(0, 0);
		TileKey second = new TileKey(1, 0);
		assertEquals(Set.of(first), drain(stream, HOME, first::equals));
		assertEquals(Set.of(second), drain(stream, HOME, Set.of(first, second)::contains));
	}

	@Test
	void aMoveSendsOnlyNewTilesAndAReturnSendsThemAgain() {
		TerrainStream stream = new TerrainStream();
		drain(stream, HOME);
		MapWindow east = MapWindow.around(32, 0);
		Set<TileKey> fresh = drain(stream, east);
		assertTrue(fresh.stream().noneMatch(HOME.tilesFromTheMiddle()::contains));
		assertTrue(!fresh.isEmpty() && !drain(stream, HOME).isEmpty());
	}
}
