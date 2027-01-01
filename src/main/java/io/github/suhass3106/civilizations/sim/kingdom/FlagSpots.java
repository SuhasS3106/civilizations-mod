package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.IntSummaryStatistics;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record FlagSpots(Territory land, int villageId, List<Pos> places) {
	private static final List<Integer> DISTANCES = List.of(Flags.MIN_DISTANCE + 1, 500, 600, 700, 800);
	private static final int DIRECTIONS = 16;
	private static final Set<Land> GOOD_LAND = Set.of(Land.FARMLAND, Land.FOREST, Land.OTHER);
	private static final int FLAT_DISTANCE = 16;
	private static final int MAX_STEP = 4;

	private record Candidate(Pos pos, int chunks) {
		private Candidate better(Candidate later) {
			return later.chunks > chunks ? later : this;
		}
	}

	public Optional<Pos> best(int kingdomId, Pos capital) {
		Realm realm = Realm.of(kingdomId);
		return sites(capital).filter(pos -> isFreeFor(realm, pos))
			.flatMap(pos -> candidate(realm, pos).stream())
			.reduce(Candidate::better)
			.map(Candidate::pos);
	}

	Map<Integer, Pos> foreign(int kingdomId, Pos capital) {
		Map<Integer, Pos> sites = new HashMap<>();
		sites(capital).forEach(pos -> {
			ChunkKey chunk = ChunkKey.ofBlock(pos.x(), pos.z());
			land.holderAt(chunk.x(), chunk.z()).map(Territory.Holder::kingdomId)
				.filter(id -> id != kingdomId).ifPresent(id -> sites.putIfAbsent(id, pos));
		});
		return Map.copyOf(sites);
	}

	private Stream<Pos> sites(Pos capital) {
		return DISTANCES.stream()
			.flatMap(distance -> capital.circle(distance, DIRECTIONS))
			.map(this::onGround)
			.filter(pos -> !Flags.tooClose(places, pos) && isGoodGround(pos));
	}

	private Pos onGround(Pos place) {
		return new Pos(place.x(), land.plan().sampler().naturalY(place.x(), place.z()) + 1, place.z());
	}

	private boolean isGoodGround(Pos pos) {
		WorldSampler sampler = land.plan().sampler();
		if (!GOOD_LAND.contains(sampler.land(pos.x(), pos.z())) || pos.y() - 1 <= sampler.seaLevel()) {
			return false;
		}
		IntSummaryStatistics heights = IntStream.rangeClosed(-1, 1).boxed()
			.flatMapToInt(dx -> IntStream.rangeClosed(-1, 1)
				.map(dz -> sampler.naturalY(pos.x() + dx * FLAT_DISTANCE, pos.z() + dz * FLAT_DISTANCE)))
			.summaryStatistics();
		return heights.getMax() - heights.getMin() <= MAX_STEP;
	}

	private boolean isFreeFor(Realm realm, Pos pos) {
		ChunkKey chunk = ChunkKey.ofBlock(pos.x(), pos.z());
		return Optional.ofNullable(land.tile(TileKey.of(chunk.x(), chunk.z())).seatByChunk().get(chunk.packed()))
			.map(land.seats()::realmOf)
			.filter(owner -> !owner.equals(realm))
			.isEmpty();
	}

	private Optional<Candidate> candidate(Realm realm, Pos pos) {
		LandTaken taken = LandTaken.planned(land, Seat.planned(villageId, pos, realm));
		return taken.lost().isEmpty() ? Optional.of(new Candidate(pos, taken.chunks())) : Optional.empty();
	}
}
