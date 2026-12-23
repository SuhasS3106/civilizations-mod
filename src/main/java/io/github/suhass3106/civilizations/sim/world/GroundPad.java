package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayList;
import java.util.List;

public record GroundPad(int centreX, int centreZ, int halfX, int halfZ, int surfaceY) {
	public double distance(int x, int z) {
		double outsideX = Math.max(0, Math.abs(x - centreX) - halfX);
		double outsideZ = Math.max(0, Math.abs(z - centreZ) - halfZ);
		return Math.sqrt(outsideX * outsideX + outsideZ * outsideZ);
	}

	public List<ChunkKey> chunks() {
		ChunkKey first = ChunkKey.ofBlock(centreX - halfX, centreZ - halfZ);
		ChunkKey last = ChunkKey.ofBlock(centreX + halfX, centreZ + halfZ);
		List<ChunkKey> chunks = new ArrayList<>();
		for (int x = first.x(); x <= last.x(); x++) {
			for (int z = first.z(); z <= last.z(); z++) {
				chunks.add(new ChunkKey(x, z));
			}
		}
		return chunks;
	}
}
