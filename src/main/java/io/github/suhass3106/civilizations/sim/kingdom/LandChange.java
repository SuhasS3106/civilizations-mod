package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public record LandChange(Territory before, Territory after, Map<TileKey, LandTile> old, Map<TileKey, LandTile> now) {
	public static LandChange of(Territory before, Seats seats) {
		LandChange change = new LandChange(before, before.with(seats), new ConcurrentHashMap<>(), new ConcurrentHashMap<>());
		change.follow();
		change.after.keepTiles(before, change.now.keySet());
		return change;
	}

	private void follow() {
		Set<TileKey> wave = new HashSet<>(before.tilesNear(changedKeys()));
		wave.addAll(after.tilesNear(changedKeys()));
		while (!wave.isEmpty()) {
			calculate(wave);
			wave = wave.stream()
				.filter(this::isDifferent)
				.flatMap(key -> key.around().stream())
				.filter(key -> !now.containsKey(key))
				.collect(Collectors.toSet());
		}
		calculate(homesOfTheLands());
	}

	private Set<String> changedKeys() {
		return before.seats().changedKeys(after.seats(), before.plan());
	}

	private void calculate(Collection<TileKey> keys) {
		keys.parallelStream().forEach(key -> {
			old.put(key, before.tile(key));
			now.put(key, after.tile(key));
		});
	}

	private Set<TileKey> homesOfTheLands() {
		return now.values().stream()
			.flatMap(tile -> tile.landByChunk().values().stream())
			.map(TileKey::of)
			.filter(key -> !now.containsKey(key))
			.collect(Collectors.toSet());
	}

	private boolean isDifferent(TileKey key) {
		Map<Long, String> seats = old.get(key).seatByChunk();
		return !seats.equals(now.get(key).seatByChunk()) || seats.values().stream()
			.distinct()
			.anyMatch(seat -> !Objects.equals(before.seats().realmOf(seat), after.seats().realmOf(seat)));
	}
}
