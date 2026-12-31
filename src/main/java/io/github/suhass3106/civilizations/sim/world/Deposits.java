package io.github.suhass3106.civilizations.sim.world;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Deposits {
	public static final int TILE_CHUNKS = 32;
	public static final int SQUARE_CELLS = 6;
	public static final int SQUARE_TILES = SQUARE_CELLS * SettlementSites.CELL / (TILE_CHUNKS * 16);
	private static final double COAL_IN_ROCKS = 0.7;
	private static final double COAL_ELSEWHERE = 0.1;
	private static final double ADDITIONAL_OIL = 0.01;
	private static final int OIL_ATTEMPTS = 48;
	private static final int SHALLOW = 16;
	private static final int TOWN_DISTANCE = SettlementPlanner.HALF_CAPITAL + 16;
	private static final int MAX_DIGITS = 8;
	private static final List<String> OIL_BIOMES = List.of("desert", "swamp", "plains");
	private static final Pattern KEY =
		Pattern.compile("d:(-?\\d{1," + MAX_DIGITS + "}):(-?\\d{1," + MAX_DIGITS + "}):(\\d)");

	public enum Kind {
		COAL,
		OIL
	}

	public record Deposit(String key, Kind kind, int chunkX, int chunkZ) {
	}

	private record Square(int x, int z) {
	}

	private record Place(int chunkX, int chunkZ) {
		private int x() {
			return (chunkX << 4) + 8;
		}

		private int z() {
			return (chunkZ << 4) + 8;
		}
	}

	private final long worldSeed;
	private final WorldSampler sampler;
	private final SettlementSites sites;
	private final Map<Square, Place> certainOil = new ConcurrentHashMap<>();

	public Deposits(long worldSeed, WorldSampler sampler, SettlementSites sites) {
		this.worldSeed = worldSeed;
		this.sampler = sampler;
		this.sites = sites;
	}

	public static int tile(int chunk) {
		return Math.floorDiv(chunk, TILE_CHUNKS);
	}

	public Optional<Deposit> at(int chunkX, int chunkZ) {
		return inTile(tile(chunkX), tile(chunkZ)).stream()
			.filter(deposit -> deposit.chunkX() == chunkX && deposit.chunkZ() == chunkZ)
			.findFirst();
	}

	public Optional<Deposit> byKey(String key) {
		Matcher matcher = KEY.matcher(key);
		return matcher.matches()
			? inTile(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))).stream()
				.filter(deposit -> deposit.key().equals(key)).findFirst()
			: Optional.empty();
	}

	public List<Deposit> inTile(int tileX, int tileZ) {
		Optional<Deposit> oil = oil(tileX, tileZ);
		Optional<Deposit> coal = coal(tileX, tileZ)
			.filter(c -> oil.filter(o -> o.chunkX() == c.chunkX() && o.chunkZ() == c.chunkZ()).isEmpty());
		return List.of(coal, oil).stream().flatMap(Optional::stream).toList();
	}

	private Optional<Deposit> coal(int tileX, int tileZ) {
		SplittableRandom random = random(Kind.COAL.ordinal(), tileX, tileZ);
		Place place = placeIn(random, tileX, tileZ, 1);
		double chance = sampler.land(place.x(), place.z()) == Land.ROCKY ? COAL_IN_ROCKS : COAL_ELSEWHERE;
		return random.nextDouble() < chance && isOpen(place) && sampler.land(place.x(), place.z()) != Land.OCEAN
			? Optional.of(deposit(Kind.COAL, place))
			: Optional.empty();
	}

	private Optional<Deposit> oil(int tileX, int tileZ) {
		Square square = new Square(Math.floorDiv(tileX, SQUARE_TILES), Math.floorDiv(tileZ, SQUARE_TILES));
		Place certain = certainOil.computeIfAbsent(square, s -> certainOil(s.x(), s.z()));
		if (Math.floorDiv(certain.chunkX(), TILE_CHUNKS) == tileX && Math.floorDiv(certain.chunkZ(), TILE_CHUNKS) == tileZ) {
			return Optional.of(deposit(Kind.OIL, certain));
		}
		SplittableRandom random = random(Kind.OIL.ordinal(), tileX, tileZ);
		Place place = placeIn(random, tileX, tileZ, 1);
		return random.nextDouble() < ADDITIONAL_OIL && holdsOil(place) && isOpen(place)
			? Optional.of(deposit(Kind.OIL, place))
			: Optional.empty();
	}

	private Place certainOil(int squareX, int squareZ) {
		SplittableRandom random = random(Kind.values().length, squareX, squareZ);
		Place open = null;
		Place last = null;
		for (int attempt = 0; attempt < OIL_ATTEMPTS; attempt++) {
			last = placeIn(random, squareX * SQUARE_TILES, squareZ * SQUARE_TILES, SQUARE_TILES);
			boolean isOpen = isOpen(last);
			if (isOpen && holdsOil(last)) {
				return last;
			}
			open = open == null && isOpen ? last : open;
		}
		return open == null ? last : open;
	}

	private boolean holdsOil(Place place) {
		if (sampler.land(place.x(), place.z()) == Land.OCEAN) {
			return sampler.naturalY(place.x(), place.z()) >= sampler.seaLevel() - SHALLOW;
		}
		String biome = sampler.biome(place.x(), place.z());
		return OIL_BIOMES.stream().anyMatch(biome::contains);
	}

	private boolean isOpen(Place place) {
		return sites.near(place.x(), place.z(), TOWN_DISTANCE).isEmpty();
	}

	private static Deposit deposit(Kind kind, Place place) {
		String key = "d:" + Math.floorDiv(place.chunkX(), TILE_CHUNKS) + ":" + Math.floorDiv(place.chunkZ(), TILE_CHUNKS)
			+ ":" + kind.ordinal();
		return new Deposit(key, kind, place.chunkX(), place.chunkZ());
	}

	private static Place placeIn(SplittableRandom random, int tileX, int tileZ, int tiles) {
		int span = tiles * TILE_CHUNKS;
		return new Place(tileX * TILE_CHUNKS + random.nextInt(span), tileZ * TILE_CHUNKS + random.nextInt(span));
	}

	private SplittableRandom random(int layer, int x, int z) {
		long seed = new SplittableRandom(worldSeed ^ 0x6A09E667F3BCC909L + layer).nextLong() + x * 0x9E3779B97F4A7C15L;
		return new SplittableRandom(new SplittableRandom(seed).nextLong() + z * 0xC2B2AE3D27D4EB4FL);
	}
}
