package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class LandEdges {
	public static final int LENGTH = 16;

	private static final int LAST_BLOCK = LENGTH - 1;

	public record Edge(int x, int z, int dx, int dz, Resource resource) {
		public double distanceSquared(double fromX, double fromZ) {
			double middleX = x + dx * LENGTH / 2.0 - fromX;
			double middleZ = z + dz * LENGTH / 2.0 - fromZ;
			return middleX * middleX + middleZ * middleZ;
		}
	}

	private LandEdges() {
	}

	public static List<Edge> of(Map<ChunkKey, Optional<District>> known) {
		List<Edge> edges = new ArrayList<>();
		known.forEach((chunk, district) -> district
			.filter(land -> land.resource() != null)
			.ifPresent(land -> addEdges(edges, known, chunk, land)));
		return edges;
	}

	private static void addEdges(List<Edge> edges, Map<ChunkKey, Optional<District>> known, ChunkKey chunk, District land) {
		int west = chunk.x() << 4;
		int north = chunk.z() << 4;
		if (endsAt(known, new ChunkKey(chunk.x() - 1, chunk.z()), land)) {
			edges.add(new Edge(west, north, 0, 1, land.resource()));
		}
		if (endsAt(known, new ChunkKey(chunk.x() + 1, chunk.z()), land)) {
			edges.add(new Edge(west + LAST_BLOCK, north, 0, 1, land.resource()));
		}
		if (endsAt(known, new ChunkKey(chunk.x(), chunk.z() - 1), land)) {
			edges.add(new Edge(west, north, 1, 0, land.resource()));
		}
		if (endsAt(known, new ChunkKey(chunk.x(), chunk.z() + 1), land)) {
			edges.add(new Edge(west, north + LAST_BLOCK, 1, 0, land.resource()));
		}
	}

	private static boolean endsAt(Map<ChunkKey, Optional<District>> known, ChunkKey neighbour, District land) {
		Optional<District> other = known.get(neighbour);
		return other != null && other.filter(district -> district.key().equals(land.key())).isEmpty();
	}
}
