package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.LandMap.TileKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.FakePlan;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.Reach;
import io.github.suhass3106.civilizations.sim.world.Reaches;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class LandMapTest {
	private static final long SEED = 5L;
	private static final int TEN_CHUNKS = 100;
	private static final int TWENTY_CHUNKS = 200;

	private final CivWorldState state = new CivWorldState();
	private final Kingdom red = Kingdoms.create(state, "Red", 0x111111);
	private final Kingdom blue = Kingdoms.create(state, "Blue", 0x222222);

	private Village town(Kingdom kingdom, int chunkX, int chunkZ) {
		return plant(state, kingdom, chunkX, chunkZ);
	}

	private static Village plant(CivWorldState state, Kingdom kingdom, int chunkX, int chunkZ) {
		int id = state.villages.size() + 1;
		Village village = new Village(id, "Town " + id, new Pos(chunkX * 16 + 8, 64, chunkZ * 16 + 8), id);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);
		return village;
	}

	private static Land forestOr(Land other, int x, int z) {
		return isForest(x >> 4, z >> 4) ? Land.FOREST : other;
	}

	private static boolean isForest(int chunkX, int chunkZ) {
		return chunkX >= 76 && chunkX < 84 && chunkZ >= 76 && chunkZ < 84;
	}

	private static WorldPlanView forest() {
		return new FakePlan(SEED, new FakeSampler().land((x, z) -> forestOr(Land.OTHER, x, z)));
	}

	private static WorldPlanView meadow() {
		return new FakePlan(SEED, new FakeSampler().land((x, z) -> Land.OTHER));
	}

	private LandMap map(WorldPlanView plan, int maxCost) {
		return new LandMap(plan, new Reaches(plan.sampler(), maxCost), Seats.of(state));
	}

	private static Optional<String> seat(LandMap map, int chunkX, int chunkZ) {
		ChunkKey chunk = new ChunkKey(chunkX, chunkZ);
		return Optional.ofNullable(map.tile(TileKey.of(chunkX, chunkZ)).seatByChunk().get(chunk.packed()));
	}

	private static Optional<Realm> realm(LandMap map, int chunkX, int chunkZ) {
		return seat(map, chunkX, chunkZ).map(map.seats()::realmOf);
	}

	private static String forestKey(WorldPlanView plan) {
		return plan.lands().at(80, 80).orElseThrow().key();
	}

	private static Optional<Realm> forestRealm(WorldPlanView plan, LandMap map) {
		String key = forestKey(plan);
		int chunk = 76;
		return Optional.ofNullable(map.tile(TileKey.of(chunk, chunk)).seatByLand().get(key)).map(map.seats()::realmOf);
	}

	@Test
	void aSmallGapBetweenTwoTownsIsFilled() {
		town(red, 0, 0);
		town(red, 19, 0);
		LandMap map = map(meadow(), 50);
		assertEquals(Optional.of("v:1"), seat(map, 5, 0));
		for (int x = 6; x <= 9; x++) {
			assertEquals(Optional.of("v:1"), seat(map, x, 0), "chunk " + x);
		}
		for (int x = 10; x <= 13; x++) {
			assertEquals(Optional.of("v:2"), seat(map, x, 0), "chunk " + x);
		}
	}

	@Test
	void aWideGapStaysFree() {
		town(red, 0, 0);
		town(red, 28, 0);
		assertEquals(Optional.empty(), seat(map(meadow(), 50), 14, 0));
	}

	@Test
	void aGapBetweenTwoKingdomsStaysFree() {
		town(red, 0, 0);
		town(blue, 19, 0);
		assertEquals(Optional.empty(), seat(map(meadow(), 50), 8, 0));
	}

	@Test
	void oceanInAGapStaysFree() {
		town(red, 0, 0);
		town(red, 19, 0);
		WorldPlanView plan = new FakePlan(SEED,
			new FakeSampler().land((x, z) -> x >> 4 == 9 ? Land.OCEAN : Land.OTHER));
		LandMap map = map(plan, 50);
		for (int x = 6; x <= 13; x++) {
			assertEquals(Optional.empty(), seat(map, x, 0), "chunk " + x);
		}
	}

	@Test
	void aForestInAKingdomBelongsToIt() {
		town(red, 72, 80);
		WorldPlanView plan = forest();
		LandMap map = map(plan, TEN_CHUNKS);
		assertEquals(Optional.of(Realm.of(red.id)), forestRealm(plan, map));
		assertEquals(Optional.of("v:1"), seat(map, 80, 80));
	}

	@Test
	void aForestBetweenTwoKingdomsBelongsToTheLongerBorder() {
		town(blue, 90, 80);
		town(red, 72, 80);
		WorldPlanView plan = forest();
		LandMap map = map(plan, TEN_CHUNKS);
		assertEquals(Optional.of(Realm.of(red.id)), forestRealm(plan, map));
		assertEquals(Map.of(Relations.key(red.id, blue.id), 1),
			map.tile(TileKey.of(76, 76)).contestedLands());
	}

	@Test
	void aClaimIsStrongerThanTheLongerBorder() {
		town(blue, 90, 80);
		town(red, 72, 80);
		WorldPlanView plan = forest();
		state.claimedLands.put(forestKey(plan), blue.id);
		LandMap map = map(plan, TEN_CHUNKS);
		assertEquals(Optional.of(Realm.of(blue.id)), forestRealm(plan, map));
		assertEquals(Map.of(), map.tile(TileKey.of(76, 76)).contestedLands());
	}

	@Test
	void aClaimFarFromHomeHasItsOwnKey() {
		WorldPlanView plan = forest();
		state.claimedLands.put(forestKey(plan), blue.id);
		LandMap map = map(plan, TEN_CHUNKS);
		assertEquals(Optional.of(forestKey(plan)), seat(map, 80, 80));
		assertEquals(Optional.of(Realm.of(blue.id)), realm(map, 80, 80));
	}

	@Test
	void aForestThatTouchesNobodyIsFree() {
		town(red, 40, 80);
		WorldPlanView plan = forest();
		LandMap map = map(plan, TEN_CHUNKS);
		assertEquals(Optional.empty(), forestRealm(plan, map));
		assertEquals(Optional.empty(), seat(map, 80, 80));
	}

	@Test
	void aForestWithATownInItBelongsToTheTown() {
		town(blue, 72, 80);
		town(red, 80, 80);
		WorldPlanView plan = forest();
		assertEquals(Optional.of(Realm.of(red.id)), forestRealm(plan, map(plan, 60)));
	}

	@Test
	void anEmptyScrapGoesToTheKingdomAroundIt() {
		cutRedInTwo();
		WorldPlanView plan = forest();
		LandMap map = map(plan, TWENTY_CHUNKS);
		assertEquals(Optional.of(Realm.of(blue.id)), forestRealm(plan, map));
		assertEquals(Optional.of(Realm.of(red.id)), realm(map, 72, 80));
		assertEquals(Optional.of(Realm.of(blue.id)), realm(map, 86, 80));
	}

	@Test
	void aCutPieceWithATownStaysWithItsKingdom() {
		cutRedInTwo();
		town(red, 88, 80);
		LandMap map = map(forest(), TWENTY_CHUNKS);
		assertEquals(Optional.of("v:4"), seat(map, 88, 80));
		assertEquals(Optional.of(Realm.of(red.id)), realm(map, 88, 80));
	}

	private void cutRedInTwo() {
		town(red, 72, 80);
		town(blue, 80, 70);
		town(blue, 80, 90);
	}

	@Test
	void aScrapInTheWildBecomesFree() {
		town(red, 72, 80);
		WorldPlanView plan = new FakePlan(SEED, new FakeSampler().land((x, z) ->
			forestOr(z >> 4 >= 76 && z >> 4 < 84 ? Land.OTHER : Land.OCEAN, x, z)));
		assertEquals(Optional.of("v:1"), seat(map(plan, TWENTY_CHUNKS), 86, 80));
		state.claimedLands.put(forestKey(plan), blue.id);
		assertEquals(Optional.empty(), seat(map(plan, TWENTY_CHUNKS), 86, 80));
	}

	@Test
	void aPlantedTownTakesLand() {
		town(red, 0, 0);
		WorldPlanView plan = meadow();
		long before = chunksOf("v:1", map(plan, Reach.DEFAULT_MAX_COST));
		town(blue, 38, 0);
		LandMap after = map(plan, Reach.DEFAULT_MAX_COST);
		assertEquals(Optional.of("v:2"), seat(after, 38, 0));
		assertTrue(chunksOf("v:1", after) < before);
		assertTrue(commonChunks(after) > 0);
	}

	private long chunksOf(String seat, LandMap map) {
		return tilesAround().stream()
			.flatMap(tile -> map.tile(tile).seatByChunk().values().stream())
			.filter(seat::equals)
			.count();
	}

	private int commonChunks(LandMap map) {
		return tilesAround().stream()
			.mapToInt(tile -> map.tile(tile).commonChunks().getOrDefault(Relations.key(red.id, blue.id), 0))
			.sum();
	}

	private static List<TileKey> tilesAround() {
		List<TileKey> tiles = new ArrayList<>();
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 0; z++) {
				tiles.add(new TileKey(x, z));
			}
		}
		return tiles;
	}

	@Test
	void aCaptureMovesTheLandTheForestAndTheGap() {
		Village captured = town(red, 72, 80);
		town(red, 43, 80);
		WorldPlanView plan = forest();
		assertEquals(Optional.of(Realm.of(red.id)), realm(map(plan, TEN_CHUNKS), 57, 80));
		Kingdoms.addVillage(state, blue, captured);
		LandMap after = map(plan, TEN_CHUNKS);
		assertEquals(Optional.of(Realm.of(blue.id)), realm(after, 72, 80));
		assertEquals(Optional.of(Realm.of(blue.id)), forestRealm(plan, after));
		assertEquals(Optional.empty(), realm(after, 57, 80));
	}

	@Test
	void neighbourTilesAgree() {
		for (long seed = 0; seed < 20; seed++) {
			LandMap map = noisyWorld(seed);
			Map<Long, String> fromTiles = new HashMap<>();
			for (TileKey tile : List.of(new TileKey(0, 0), new TileKey(1, 0), new TileKey(0, 1), new TileKey(1, 1))) {
				fromTiles.putAll(map.tile(tile).seatByChunk());
			}
			assertFalse(fromTiles.isEmpty());
			assertEquals(map.owners(square(0, 2 * LandMap.TILE)), fromTiles, "seed " + seed);
		}
	}

	@Test
	void noScrapsInOneHundredWorlds() {
		LongStream.range(0, 100).parallel().forEach(seed ->
			assertEquals(List.of(), scraps(noisyWorld(seed)), "seed " + seed));
	}

	private static List<ChunkKey> square(int first, int size) {
		List<ChunkKey> chunks = new ArrayList<>();
		for (int x = first; x < first + size; x++) {
			for (int z = first; z < first + size; z++) {
				chunks.add(new ChunkKey(x, z));
			}
		}
		Collections.reverse(chunks);
		return chunks;
	}

	@Test
	void aPartCalculationIsEqualToAFullOne() {
		LongStream.range(0, 60).forEach(seed -> {
			WorldPlanView plan = noisyPlan(seed);
			CivWorldState state = noisyState(seed, plan);
			Territory before = new Territory(plan, state);
			List<TileKey> area = new ArrayList<>(TileKey.near(new ChunkKey(48, 48), 112));
			area.parallelStream().forEach(before::tile);
			change(state, plan, seed);
			Territory after = LandChange.of(before, Seats.of(state)).after();
			Territory full = new Territory(plan, state);
			area.forEach(tile -> assertEquals(full.tile(tile), after.tile(tile), "seed " + seed + " " + tile));
		});
	}

	private static void change(CivWorldState state, WorldPlanView plan, long seed) {
		SplittableRandom random = new SplittableRandom(~seed);
		Kingdom second = state.kingdoms.get(1);
		switch ((int) (seed % 6)) {
			case 0 -> plant(state, second, random.nextInt(96), random.nextInt(96));
			case 1 -> Kingdoms.addVillage(state, second, state.villages.getFirst());
			case 2 -> state.villages.removeFirst();
			case 3 -> state.claimedLands.clear();
			case 4 -> second.siteCell = "1:0";
			default -> plan.lands().at(random.nextInt(96), random.nextInt(96))
				.ifPresent(land -> state.claimedLands.put(land.key(), state.kingdoms.getFirst().id));
		}
	}

	@Test
	void onlyLandNearAChangeIsCalculatedAgain() {
		WorldPlanView plan = meadow();
		town(red, 0, 0);
		Territory before = new Territory(plan, state);
		LandTile far = before.tile(new TileKey(6, 0));
		town(blue, 20, 0);
		LandChange change = LandChange.of(before, Seats.of(state));
		assertSame(far, change.after().tile(new TileKey(6, 0)));
		assertFalse(change.now().containsKey(new TileKey(6, 0)));
		assertTrue(change.now().containsKey(TileKey.of(20, 0)));
	}

	private static LandMap noisyWorld(long seed) {
		WorldPlanView plan = noisyPlan(seed);
		return new LandMap(plan, new Reaches(plan.sampler(), Reach.DEFAULT_MAX_COST), Seats.of(noisyState(seed, plan)));
	}

	private static WorldPlanView noisyPlan(long seed) {
		return new FakePlan(seed, new FakeSampler().land((x, z) -> patch(seed, x, z)));
	}

	private static CivWorldState noisyState(long seed, WorldPlanView plan) {
		CivWorldState state = new CivWorldState();
		Kingdom first = Kingdoms.create(state, "First", 0x111111);
		first.siteCell = "0:0";
		Kingdom second = Kingdoms.create(state, "Second", 0x222222);
		SplittableRandom random = new SplittableRandom(seed);
		for (int i = 0; i < 4; i++) {
			plant(state, i % 2 == 0 ? first : second, random.nextInt(96), random.nextInt(96));
		}
		plan.lands().at(random.nextInt(96), random.nextInt(96))
			.ifPresent(land -> state.claimedLands.put(land.key(), second.id));
		return state;
	}

	private static Land patch(long seed, int x, int z) {
		long mixed = new SplittableRandom(seed + Math.floorDiv(x, 176) * 7919L).nextLong() + Math.floorDiv(z, 176);
		return switch (new SplittableRandom(mixed).nextInt(10)) {
			case 0, 1 -> Land.FOREST;
			case 2 -> Land.ROCKY;
			case 3 -> Land.RIVER;
			case 4 -> Land.OCEAN;
			default -> Land.FARMLAND;
		};
	}

	private static List<Long> scraps(LandMap map) {
		int size = 3 * LandMap.TILE;
		Map<Long, String> owners = map.owners(square(0, size));
		Set<Long> anchors = anchors(map);
		assertFalse(owners.isEmpty());
		List<Long> scraps = new ArrayList<>();
		Set<Long> seen = new HashSet<>();
		for (long start : owners.keySet()) {
			if (!seen.add(start)) {
				continue;
			}
			Realm realm = map.seats().realmOf(owners.get(start));
			boolean fixed = false;
			Queue<Long> queue = new ArrayDeque<>(List.of(start));
			while (!queue.isEmpty()) {
				long packed = queue.remove();
				ChunkKey chunk = ChunkKey.unpack(packed);
				fixed |= anchors.contains(packed) || chunk.x() == 0 || chunk.z() == 0
					|| chunk.x() == size - 1 || chunk.z() == size - 1;
				chunk.sides().stream().map(ChunkKey::packed)
					.filter(next -> owners.containsKey(next) && map.seats().realmOf(owners.get(next)).equals(realm))
					.filter(seen::add)
					.forEach(queue::add);
			}
			if (!fixed) {
				scraps.add(start);
			}
		}
		return scraps;
	}

	private static Set<Long> anchors(LandMap map) {
		Set<Long> anchors = new HashSet<>();
		for (SettlementSite site : map.plan().sites().near(768, 768, 1536)) {
			anchors.add(ChunkKey.ofBlock(site.x(), site.z()).packed());
		}
		map.seats().planted().forEach(seat ->
			anchors.add(ChunkKey.ofBlock(seat.pad().centreX(), seat.pad().centreZ()).packed()));
		map.seats().claims().keySet().forEach(key ->
			anchors.addAll(map.plan().lands().byKey(key).orElseThrow().chunks()));
		return anchors;
	}
}
