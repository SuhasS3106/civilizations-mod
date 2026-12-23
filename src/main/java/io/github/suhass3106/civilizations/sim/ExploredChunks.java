package io.github.suhass3106.civilizations.sim;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

public final class ExploredChunks {
	public static final int REVEAL_RADIUS = 8;

	private static final int TILE_SHIFT = 4;
	private static final int TILE_CHUNKS = 1 << TILE_SHIFT;
	private static final int TILE_BITS = TILE_CHUNKS * TILE_CHUNKS;
	private static final int TILE_WORDS = TILE_BITS / Long.SIZE;
	private static final int PACKED_WORDS = 1 + TILE_WORDS;

	public record Bounds(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
	}

	private final Map<Long, BitSet> tiles = new TreeMap<>();
	private final Set<String> districts = new TreeSet<>();
	private int revision;

	public ExploredChunks(Set<String> districts) {
		this.districts.addAll(districts);
	}

	public static ExploredChunks unpack(long[] packed, Set<String> districts) {
		if (packed.length % PACKED_WORDS != 0) {
			throw new IllegalArgumentException("explored chunks have " + packed.length + " numbers");
		}
		ExploredChunks explored = new ExploredChunks(districts);
		for (int at = 0; at < packed.length; at += PACKED_WORDS) {
			explored.tiles.put(packed[at], BitSet.valueOf(Arrays.copyOfRange(packed, at + 1, at + PACKED_WORDS)));
		}
		return explored;
	}

	public long[] pack() {
		long[] packed = new long[tiles.size() * PACKED_WORDS];
		int at = 0;
		for (Map.Entry<Long, BitSet> tile : tiles.entrySet()) {
			packed[at] = tile.getKey();
			long[] words = tile.getValue().toLongArray();
			System.arraycopy(words, 0, packed, at + 1, words.length);
			at += PACKED_WORDS;
		}
		return packed;
	}

	public boolean revealAround(int chunkX, int chunkZ) {
		boolean changed = false;
		for (int dz = -REVEAL_RADIUS; dz <= REVEAL_RADIUS; dz++) {
			for (int dx = -REVEAL_RADIUS; dx <= REVEAL_RADIUS; dx++) {
				if (dx * dx + dz * dz <= REVEAL_RADIUS * REVEAL_RADIUS) {
					changed |= reveal(chunkX + dx, chunkZ + dz);
				}
			}
		}
		if (changed) {
			revision++;
		}
		return changed;
	}

	private boolean reveal(int chunkX, int chunkZ) {
		BitSet tile = tiles.computeIfAbsent(tileOf(chunkX, chunkZ), ignored -> new BitSet(TILE_BITS));
		int bit = bitOf(chunkX, chunkZ);
		if (tile.get(bit)) {
			return false;
		}
		tile.set(bit);
		return true;
	}

	public boolean contains(int chunkX, int chunkZ) {
		BitSet tile = tiles.get(tileOf(chunkX, chunkZ));
		return tile != null && tile.get(bitOf(chunkX, chunkZ));
	}

	public Set<String> districts() {
		return districts;
	}

	public int revision() {
		return revision;
	}

	public Optional<Bounds> bounds() {
		if (tiles.isEmpty()) {
			return Optional.empty();
		}
		int minX = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (long tile : tiles.keySet()) {
			int x = (int) (tile >> Integer.SIZE);
			int z = (int) tile;
			minX = Math.min(minX, x);
			minZ = Math.min(minZ, z);
			maxX = Math.max(maxX, x);
			maxZ = Math.max(maxZ, z);
		}
		return Optional.of(new Bounds(minX << TILE_SHIFT, minZ << TILE_SHIFT,
			(maxX << TILE_SHIFT) + TILE_CHUNKS - 1, (maxZ << TILE_SHIFT) + TILE_CHUNKS - 1));
	}

	private static long tileOf(int chunkX, int chunkZ) {
		return (long) (chunkX >> TILE_SHIFT) << Integer.SIZE | Integer.toUnsignedLong(chunkZ >> TILE_SHIFT);
	}

	private static int bitOf(int chunkX, int chunkZ) {
		return (chunkZ & TILE_CHUNKS - 1) << TILE_SHIFT | chunkX & TILE_CHUNKS - 1;
	}

	public ExploredChunks copy() {
		return unpack(pack(), districts);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ExploredChunks other && tiles.equals(other.tiles) && districts.equals(other.districts);
	}

	@Override
	public int hashCode() {
		return 31 * tiles.hashCode() + districts.hashCode();
	}
}
